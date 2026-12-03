package com.phuclong.entity;

/** Loại đối tác giao hàng. */
public enum PartnerType {
    INTERNAL("Nội bộ cửa hàng"),
    THIRD_PARTY("Đối tác bên ngoài");

    private final String label;

    PartnerType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
