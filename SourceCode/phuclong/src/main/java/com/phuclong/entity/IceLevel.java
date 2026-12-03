package com.phuclong.entity;

/** Mức đá khách chọn cho 1 ly. */
public enum IceLevel {
    NONE("Không đá"),
    LESS("Ít đá"),
    NORMAL("Đá bình thường"),
    MORE("Nhiều đá");

    private final String label;

    IceLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
