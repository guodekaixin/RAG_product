package com.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.common.Result;
import com.demo.common.ResultCode;
import com.demo.entity.Category;
import com.demo.exception.BusinessException;
import com.demo.mapper.CategoryMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 能力：图片识别填商品 / 自然语言需求解析（智谱 GLM）。
 * key 通过环境变量 ZHIPU_API_KEY 注入。
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    @Value("${zhipu.api-key:}")
    private String apiKey;

    @Value("${zhipu.base-url:https://open.bigmodel.cn/api/paas/v4}")
    private String baseUrl;

    @Value("${zhipu.vision-model:glm-4.6v-flash}")
    private String visionModel;

    @Value("${zhipu.text-model:glm-4-flash}")
    private String textModel;

    private final CategoryMapper categoryMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public AiController(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @PostMapping("/fill-from-image")
    public Result<Map<String, Object>> fillFromImage(@RequestBody Map<String, Object> body) {
        String image = body.get("image") == null ? null : String.valueOf(body.get("image"));
        if (image == null || image.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请先选择图片");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(ResultCode.ERROR, "未配置智谱 Key（ZHIPU_API_KEY）");
        }
        List<String> names = categoryNames();

        List<Map<String, Object>> content = new ArrayList<>();
        Map<String, Object> imgPart = new LinkedHashMap<>();
        imgPart.put("type", "image_url");
        imgPart.put("image_url", Map.of("url", image));
        content.add(imgPart);
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("type", "text");
        textPart.put("text", "请识别图片中的商品，输出严格 JSON（不要代码块）："
                + "{\"name\":\"商品标题(<=30字)\",\"description\":\"卖点描述(<=120字)\","
                + "\"price\":数字,\"unit\":\"单位如500g/件\",\"origin\":\"产地\","
                + "\"categoryName\":\"从以下分类中选一个：" + String.join("、", names) + "\"}");
        content.add(textPart);

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是电商上架助手，只输出 JSON。"));
        messages.add(Map.of("role", "user", "content", content));

        JsonNode json;
        try {
            json = chat(visionModel, messages);
        } catch (BusinessException e) {
            // 主模型限流(1305)时回退到备用视觉模型
            json = chat("glm-4v-flash", messages);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", json.path("name").asText(""));
        out.put("description", json.path("description").asText(""));
        out.put("price", json.path("price").isNumber() ? json.path("price").asDouble() : null);
        out.put("unit", json.path("unit").asText(""));
        out.put("origin", json.path("origin").asText(""));
        String catName = json.path("categoryName").asText("");
        out.put("categoryName", catName);
        out.put("categoryId", matchCategory(catName));
        return Result.success(out);
    }

    @PostMapping("/parse-demand")
    public Result<Map<String, Object>> parseDemand(@RequestBody Map<String, Object> body) {
        String query = body.get("query") == null ? "" : String.valueOf(body.get("query")).trim();
        if (query.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请输入需求描述");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(ResultCode.ERROR, "未配置智谱 Key（ZHIPU_API_KEY）");
        }
        List<String> names = categoryNames();
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是电商搜索助手，只输出 JSON。"));
        messages.add(Map.of("role", "user", "content",
                "把用户需求解析为筛选条件，输出严格 JSON（不要代码块）："
                        + "{\"keywords\":[\"关键词\"],\"categoryName\":\"从以下分类选一个或空字符串：" + String.join("、", names)
                        + "\",\"priceMin\":数字或null,\"priceMax\":数字或null,\"reason\":\"一句话解释\"}。用户需求：" + query));

        JsonNode json = chat(textModel, messages);
        List<String> keywords = new ArrayList<>();
        for (JsonNode k : json.path("keywords")) {
            if (k.isTextual() && !k.asText().isBlank()) {
                keywords.add(k.asText());
            }
        }
        String catName = json.path("categoryName").asText("");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("keywords", keywords);
        out.put("categoryName", catName);
        out.put("categoryId", matchCategory(catName));
        out.put("priceMin", json.path("priceMin").isNumber() ? json.path("priceMin").asDouble() : null);
        out.put("priceMax", json.path("priceMax").isNumber() ? json.path("priceMax").asDouble() : null);
        out.put("reason", json.path("reason").asText(""));
        return Result.success(out);
    }

    private List<String> categoryNames() {
        List<Category> list = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1));
        return list.stream().map(Category::getName).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private Long matchCategory(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        List<Category> list = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1));
        for (Category c : list) {
            if (name.equals(c.getName()) || name.contains(c.getName()) || c.getName().contains(name)) {
                // 命中一级分类时改取其下的叶子分类，前端下拉只列叶子
                List<Category> children = list.stream()
                        .filter(x -> c.getId().equals(x.getParentId()))
                        .collect(Collectors.toList());
                return children.isEmpty() ? c.getId() : children.get(0).getId();
            }
        }
        return null;
    }

    private JsonNode chat(String model, List<Map<String, Object>> messages) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", model);
            payload.put("messages", messages);
            payload.put("stream", false);
            payload.put("temperature", 0.2);

            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(ResultCode.ERROR, "AI 服务调用失败：" + response.body());
            }
            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            return objectMapper.readTree(stripFence(content));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.ERROR, "AI 调用异常：" + e.getMessage());
        }
    }

    private String stripFence(String content) {
        String s = content.trim();
        if (s.startsWith("```")) {
            int first = s.indexOf('\n');
            if (first > 0) {
                s = s.substring(first + 1);
            }
            if (s.endsWith("```")) {
                s = s.substring(0, s.length() - 3);
            }
        }
        return s.trim();
    }
}
