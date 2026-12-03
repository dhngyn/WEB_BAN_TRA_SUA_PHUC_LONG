package com.phuclong.entity;

/** Loại phiếu kho. */
public enum InventoryTransactionType {
    IMPORT("Nhập kho"),
    EXPORT("Xuất pha chế"),
    ADJUST("Điều chỉnh kiểm kê");

    private final String label;

    InventoryTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
