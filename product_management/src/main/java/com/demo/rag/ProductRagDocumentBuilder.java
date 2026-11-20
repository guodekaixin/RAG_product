package com.demo.rag;

import com.demo.entity.Product;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 商品 RAG 文档构建器
 *
 * 作用：
 * 1. 统一生成商品标准文本
 * 2. 统一计算文本 hash
 * 3. 后续商品新增、更新、分类变更时都复用这里
 */
@Component
public class ProductRagDocumentBuilder {

    /**
     * 构建标准商品文本
     *
     * @param product      商品实体
     * @param categoryName 商品分类名称
     * @return 标准化后的商品文档文本
     */
    public String build(Product product, String categoryName) {
        // 处理分类名称为空的情况，默认设置为"未分类"
        String safeCategoryName = StringUtils.hasText(categoryName) ? categoryName : "未分类";
        
        // 处理商品描述为空的情况，默认设置为"暂无描述"
        String safeDescription = StringUtils.hasText(product.getDescription()) ? product.getDescription() : "暂无描述";
        
        // 将商品状态转换为可读文本
        String statusText = toStatusText(product.getStatus());
        
        // 格式化商品价格
        String priceText = toPriceText(product.getPrice());
        
        // 处理库存数量，如果为空则默认为0
        String stockText = product.getStock() == null ? "0" : String.valueOf(product.getStock());

        // 使用固定模板生成标准化的商品文档文本，确保同类商品的文本结构一致
        return """
                商品ID：%s
                商品名称：%s
                商品分类：%s
                价格：%s 元
                库存：%s
                状态：%s
                描述：%s
                """.formatted(
                product.getId(),
                nullToEmpty(product.getName()),
                safeCategoryName,
                priceText,
                stockText,
                statusText,
                safeDescription
        ).trim();   //去除了首尾的所有空白字符保留了中间的正常换行符 \n
    }

    /**
     * 计算标准文本的 SHA-256 哈希值
     *
     * 作用：
     * 1. 用于判断 source_text 是否发生变化
     * 2. 后面商品更新时，只有 hash 变化才需要重新生成 embedding
     */
    public String sha256(String text) {
        try {
            // 获取SHA-256消息摘要实例
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            
            // 对输入文本进行哈希计算
            byte[] hashBytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));

            // 将字节数组转换为十六进制字符串
            StringBuilder builder = new StringBuilder();
            for (byte hashByte : hashBytes) {
                builder.append(String.format("%02x", hashByte));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            // 如果算法不存在，抛出运行时异常
            throw new IllegalStateException("无法计算 SHA-256 哈希", e);
        }
    }

    /**
     * 将商品状态码转换为可读文本
     *
     * @param status 商品状态码（1表示上架，其他表示下架）
     * @return 状态文本（"已上架"或"已下架"）
     */
    private String toStatusText(Integer status) {
        if (status != null && status == 1) {
            return "已上架";
        }
        return "已下架";
    }

    /**
     * 格式化商品价格
     *
     * @param price 商品价格
     * @return 格式化的价格字符串，如果价格为空则返回"0.00"
     */
    private String toPriceText(BigDecimal price) {
        return price == null ? "0.00" : price.toPlainString();
    }

    /**
     * 处理空字符串，将null转换为空字符串
     *
     * @param value 待处理的字符串
     * @return 非空字符串或空字符串
     */
    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}