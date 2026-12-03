package com.phuclong.dto;

import java.math.BigDecimal;

/**
 * Một dòng định lượng nguyên liệu (màn hình pha chế, trang công thức).
 *
 * @param perUnit lượng cho 1 ly (hoặc 1 phần topping)
 * @param total   tổng lượng cho cả dòng món (perUnit x số ly)
 * @param source  RECIPE (công thức món) hoặc TOPPING
 */
public record RecipeLineResponse(Integer ingredientId, String ingredientName, String unit,
                                 BigDecimal perUnit, BigDecimal total, String source) {
}
