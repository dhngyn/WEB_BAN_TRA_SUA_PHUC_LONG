package com.phuclong.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Một dòng món trong đơn trả về cho giao diện.
 *
 * @param recipe định lượng nguyên liệu cần pha (chỉ có ở màn hình pha chế, nơi khác = danh sách rỗng)
 */
public record OrderItemResponse(
        Long orderDetailId,
        Integer productId,
        String productName,
        String imageUrl,
        Integer quantity,
        BigDecimal basePrice,
        Integer sizeId,
        String sizeName,
        BigDecimal sizeExtraPrice,
        String iceLevel,
        String iceLevelLabel,
        Integer sugarLevel,
        List<ToppingLine> toppings,
        BigDecimal toppingPrice,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        List<RecipeLineResponse> recipe) {
}
