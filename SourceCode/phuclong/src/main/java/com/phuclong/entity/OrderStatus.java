package com.phuclong.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Mã trạng thái đơn hàng thống nhất (mục 6.3 tài liệu) và quy tắc chuyển trạng thái.
 *
 * Luồng hợp lệ:
 *   PENDING -> CONFIRMED -> PREPARING -> READY -> DELIVERING -> COMPLETED  (giao tận nơi)
 *   PENDING -> CONFIRMED -> PREPARING -> READY -> COMPLETED                (nhận tại quầy)
 *   CANCELLED: chỉ từ PENDING, CONFIRMED hoặc DELIVERING (giao thất bại).
 */
public enum OrderStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    PREPARING("Đang pha chế"),
    READY("Sẵn sàng"),
    DELIVERING("Đang giao"),
    COMPLETED("Hoàn tất"),
    CANCELLED("Đã hủy");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Trạng thái cuối: không được đổi nữa. */
    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED;
    }

    /**
     * Danh sách trạng thái kế tiếp hợp lệ, có xét hình thức nhận hàng.
     *
     * @param method hình thức nhận hàng của đơn
     * @return tập trạng thái được phép chuyển sang
     */
    public Set<OrderStatus> nextStatuses(DeliveryMethod method) {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(PREPARING, CANCELLED);
            case PREPARING -> EnumSet.of(READY);
            case READY -> method == DeliveryMethod.PICKUP
                    ? EnumSet.of(COMPLETED)
                    : EnumSet.of(DELIVERING);
            case DELIVERING -> EnumSet.of(COMPLETED, CANCELLED);
            case COMPLETED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    /** Kiểm tra có được chuyển từ trạng thái hiện tại sang {@code target} hay không. */
    public boolean canTransitionTo(OrderStatus target, DeliveryMethod method) {
        return target != null && nextStatuses(method).contains(target);
    }
}
