package com.phuclong.dto;

import java.math.BigDecimal;
import java.util.List;

/** Kết quả tính giá giỏ hàng do backend tính (POST /api/orders/preview), không lưu đơn. */
public record OrderPreviewResponse(List<OrderItemResponse> items, BigDecimal totalAmount, int totalQuantity) {
}
