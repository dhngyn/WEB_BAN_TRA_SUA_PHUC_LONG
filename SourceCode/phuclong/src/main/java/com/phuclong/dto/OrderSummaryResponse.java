package com.phuclong.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một dòng trong danh sách đơn (màn hình nhân viên / lịch sử đơn của khách). */
public record OrderSummaryResponse(
        Long orderId,
        String customerName,
        String phone,
        String deliveryMethod,
        String deliveryMethodLabel,
        String status,
        String statusLabel,
        BigDecimal totalAmount,
        LocalDateTime orderDate,
        int itemCount,
        String itemsSummary) {
}
