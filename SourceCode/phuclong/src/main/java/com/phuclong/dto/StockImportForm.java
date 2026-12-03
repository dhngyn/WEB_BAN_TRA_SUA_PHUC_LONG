package com.phuclong.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Phiếu nhập kho (nhân viên hoặc quản lý). */
public class StockImportForm {

    @NotNull(message = "Vui lòng chọn nguyên liệu.")
    private Integer ingredientId;

    @NotNull(message = "Vui lòng nhập số lượng nhập.")
    @DecimalMin(value = "0.01", message = "Số lượng nhập phải lớn hơn 0.")
    private BigDecimal quantity;

    @DecimalMin(value = "0", message = "Đơn giá nhập không được âm.")
    private BigDecimal unitCost;

    private Integer supplierId;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
    private String note;

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public Integer getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Integer supplierId) {
        this.supplierId = supplierId;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
