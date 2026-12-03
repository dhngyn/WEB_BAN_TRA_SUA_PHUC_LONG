package com.phuclong.entity;

/** Vai trò tài khoản (mục 10.4: CUSTOMER, STAFF, MANAGER). */
public enum Role {
    CUSTOMER("Khách hàng"),
    STAFF("Nhân viên"),
    MANAGER("Quản lý");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
