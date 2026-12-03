package com.phuclong.dto;

import com.phuclong.entity.Product;
import java.math.BigDecimal;

/** Sản phẩm trả về cho giao diện (không trả trực tiếp Entity). */
public record ProductResponse(Integer productId, Integer categoryId, String categoryName, String productName,
                              String description, BigDecimal price, String imageUrl, Boolean isAvailable) {

    /** Ảnh mặc định khi sản phẩm không có ImageUrl. */
    public static final String DEFAULT_IMAGE = "/images/default-drink.svg";

    public static ProductResponse from(Product p) {
        String image = (p.getImageUrl() == null || p.getImageUrl().isBlank()) ? DEFAULT_IMAGE : p.getImageUrl();
        return new ProductResponse(p.getProductId(), p.getCategory().getCategoryId(),
                p.getCategory().getCategoryName(), p.getProductName(), p.getDescription(),
                p.getPrice(), image, p.getIsAvailable());
    }
}
