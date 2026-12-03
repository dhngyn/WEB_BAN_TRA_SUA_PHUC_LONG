package com.phuclong.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Phiếu điều chỉnh sau kiểm kê: nhập số tồn THỰC TẾ, hệ thống tự tính chênh lệch. Chỉ quản lý. */
public class StockAdjustForm {

    @NotNull(message = "Vui lòng chọn nguyên liệu.")
    private Integer ingredientId;

    @NotNull(message = "Vui lòng nhập số lượng thực tế đếm được.")
    @DecimalMin(value = "0", message = "Số lượng thực tế không được âm.")
    private BigDecimal actualQuantity;

    @NotBlank(message = "Vui lòng nhập lý do điều chỉnh.")
    @Size(max = 500, message = "Lý do tối đa 500 ký tự.")
    private String reason;

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public BigDecimal getActualQuantity() {
        return actualQuantity;
    }

    public void setActualQuantity(BigDecimal actualQuantity) {
        this.actualQuantity = actualQuantity;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
