package com.phuclong.entity;

/** Hình thức nhận hàng của đơn. */
public enum DeliveryMethod {
    DELIVERY("Giao tận nơi"),
    PICKUP("Nhận tại cửa hàng");

    private final String label;

    DeliveryMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
