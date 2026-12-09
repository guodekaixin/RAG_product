package com.demo.rag;

import com.demo.entity.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ProductRagDocumentBuilder 单元测试（纯逻辑，无外部依赖）。
 */
class ProductRagDocumentBuilderTest {

    private final ProductRagDocumentBuilder builder = new ProductRagDocumentBuilder();

    @Test
    void build_containsFields_and_hashIsSha256() {
        Product p = new Product();
        p.setId(1L);
        p.setName("测试手机");
        p.setPrice(new BigDecimal("1999.00"));
        p.setStock(10);
        p.setStatus(1);
        p.setDescription("描述文本");

        String text = builder.build(p, "手机数码");

        assertTrue(text.contains("商品ID：1"));
        assertTrue(text.contains("商品名称：测试手机"));
        assertTrue(text.contains("商品分类：手机数码"));
        assertTrue(text.contains("价格：1999.00 元"));
        assertTrue(text.contains("库存：10"));
        assertTrue(text.contains("状态：已上架"));
        assertEquals(64, builder.sha256(text).length(), "SHA-256 十六进制应为 64 位");
    }

    @Test
    void build_handlesNullCategoryAndDownStatus() {
        Product p = new Product();
        p.setId(2L);
        p.setName("内部机");
        p.setPrice(new BigDecimal("1.00"));
        p.setStock(0);
        p.setStatus(0);

        String text = builder.build(p, null);

        assertTrue(text.contains("商品分类：未分类"));
        assertTrue(text.contains("状态：已下架"));
    }
}
