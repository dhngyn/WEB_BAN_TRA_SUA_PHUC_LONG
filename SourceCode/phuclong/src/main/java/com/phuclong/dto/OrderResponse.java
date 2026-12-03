package com.phuclong.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Chi tiết đơn hàng trả về cho khách và nhân viên.
 * Dùng DTO thay vì Entity để tránh vòng lặp JSON do quan hệ 2 chiều.
 *
 * @param nextStatuses  các trạng thái được phép chuyển tiếp (giao diện nhân viên dùng để hiện nút)
 * @param stockWarnings cảnh báo thiếu nguyên liệu (chỉ tính ở màn hình pha chế cho đơn chưa pha)
 */
public record OrderResponse(
        Long orderId,
        String status,
        String statusLabel,
        String customerName,
        String phone,
        String deliveryMethod,
        String deliveryMethodLabel,
        String deliveryAddress,
        String note,
        String cancelReason,
        BigDecimal totalAmount,
        LocalDateTime orderDate,
        LocalDateTime updatedAt,
        List<OrderItemResponse> items,
        List<StatusHistoryResponse> history,
        DeliveryResponse delivery,
        List<LevelOption> nextStatuses,
        List<String> stockWarnings) {
}
