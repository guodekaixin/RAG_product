package com.demo.controller;

import com.demo.common.Result;
import com.demo.common.ResultCode;
import com.demo.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 高德逆地理编码：经纬度 -> 地址文本。
 * key 通过环境变量 AMAP_WEB_SERVICE_KEY 注入，不写进仓库。
 */
@RestController
@RequestMapping("/geo")
public class GeoController {

    @Value("${amap.web-service-key:}")
    private String webServiceKey;

    @Value("${amap.reverse-geocode-url:https://restapi.amap.com/v3/geocode/regeo}")
    private String reverseGeocodeUrl;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/regeo")
    public Result<Map<String, Object>> regeo(@RequestParam double lng, @RequestParam double lat) {
        if (lng < -180 || lng > 180 || lat < -90 || lat > 90) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "经纬度不合法");
        }
        if (webServiceKey == null || webServiceKey.isBlank()) {
            throw new BusinessException(ResultCode.ERROR, "未配置高德 WebService Key（AMAP_WEB_SERVICE_KEY）");
        }
        try {
            String url = reverseGeocodeUrl
                    + "?key=" + URLEncoder.encode(webServiceKey, StandardCharsets.UTF_8)
                    + "&location=" + URLEncoder.encode(lng + "," + lat, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = objectMapper.readTree(response.body());
            if (!"1".equals(root.path("status").asText())) {
                String info = root.path("info").asText("高德接口返回失败");
                String infocode = root.path("infocode").asText("");
                if ("10009".equals(infocode)) {
                    info = "高德 Key 平台不匹配，请使用 Web服务 类型的 Key";
                }
                throw new BusinessException(ResultCode.ERROR, info);
            }
            JsonNode regeocode = root.path("regeocode");
            JsonNode comp = regeocode.path("addressComponent");
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("formattedAddress", regeocode.path("formatted_address").asText(""));
            out.put("province", comp.path("province").asText(""));
            out.put("city", comp.path("city").asText(""));
            out.put("district", comp.path("district").asText(""));
            out.put("township", comp.path("township").asText(""));
            out.put("street", comp.path("streetNumber").path("street").asText(""));
            out.put("lng", lng);
            out.put("lat", lat);
            return Result.success(out);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.ERROR, "逆地理编码失败：" + e.getMessage());
        }
    }
}
