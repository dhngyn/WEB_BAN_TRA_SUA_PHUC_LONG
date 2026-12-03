package com.phuclong.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Thông tin giao hàng của đơn. */
public record DeliveryResponse(Integer partnerId, String partnerName, String trackingCode, BigDecimal shippingFee,
                               String status, String statusLabel, LocalDateTime handedOverAt,
                               LocalDateTime completedAt, String note) {
}
