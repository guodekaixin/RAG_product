package com.demo.dto;

import com.demo.vo.ProductVO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 偏好列表项：商品 + 时间 + 类型（浏览/ COLLECT / WANT / LIKE）。
 */
@Data
public class PreferenceItem {

    private Long productId;

    private ProductVO product;

    private LocalDateTime time;

    private String type;
}
