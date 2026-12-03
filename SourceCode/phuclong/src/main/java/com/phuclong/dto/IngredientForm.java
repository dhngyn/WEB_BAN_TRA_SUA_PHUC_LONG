package com.phuclong.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Form thêm/sửa nguyên liệu. KHÔNG có ô tồn kho: tồn kho chỉ thay đổi
 * qua phiếu nhập kho / kiểm kê để luôn có lịch sử.
 */
public class IngredientForm {

    private Integer ingredientId;

    @NotBlank(message = "Vui lòng nhập tên nguyên liệu.")
    @Size(max = 100, message = "Tên nguyên liệu tối đa 100 ký tự.")
    private String ingredientName;

    @NotBlank(message = "Vui lòng nhập đơn vị tính (g, ml, cái...).")
    @Size(max = 20, message = "Đơn vị tính tối đa 20 ký tự.")
    private String unit;

    @NotNull(message = "Vui lòng nhập mức tồn tối thiểu.")
    @DecimalMin(value = "0", message = "Mức tồn tối thiểu không được âm.")
    private BigDecimal minStock = BigDecimal.ZERO;

    private Integer supplierId;

    private Boolean isActive = Boolean.TRUE;

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getMinStock() {
        return minStock;
    }

    public void setMinStock(BigDecimal minStock) {
        this.minStock = minStock;
    }

    public Integer getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Integer supplierId) {
        this.supplierId = supplierId;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
