package com.phuclong.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Doanh thu 1 ngày (dùng vẽ biểu đồ nhiều ngày). */
public record RevenuePointResponse(LocalDate date, long totalOrders, long completedOrders,
                                   long cancelledOrders, BigDecimal revenue) {
}
