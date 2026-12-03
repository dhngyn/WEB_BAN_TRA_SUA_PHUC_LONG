package com.phuclong.entity;

/** Trạng thái của bản ghi giao hàng. */
public enum DeliveryStatus {
    DELIVERING("Đang giao"),
    DELIVERED("Đã giao"),
    FAILED("Giao thất bại");

    private final String label;

    DeliveryStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
