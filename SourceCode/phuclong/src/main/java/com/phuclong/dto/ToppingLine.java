package com.phuclong.dto;

import java.math.BigDecimal;

/** Topping đã chọn trong 1 dòng đơn (tên + giá tại thời điểm đặt). */
public record ToppingLine(Integer toppingId, String toppingName, BigDecimal price) {
}
