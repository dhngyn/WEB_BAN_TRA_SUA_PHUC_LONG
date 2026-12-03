package com.phuclong.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Form thêm/sửa size ly. */
public class SizeForm {

    private Integer sizeId;

    @NotBlank(message = "Vui lòng nhập tên size.")
    @Size(max = 20, message = "Tên size tối đa 20 ký tự.")
    private String sizeName;

    @NotNull(message = "Vui lòng nhập phụ thu.")
    @DecimalMin(value = "0", message = "Phụ thu không được âm.")
    private BigDecimal extraPrice = BigDecimal.ZERO;

    @NotNull(message = "Vui lòng nhập thứ tự.")
    private Integer sortOrder = 0;

    private Boolean isActive = Boolean.TRUE;

    public Integer getSizeId() {
        return sizeId;
    }

    public void setSizeId(Integer sizeId) {
        this.sizeId = sizeId;
    }

    public String getSizeName() {
        return sizeName;
    }

    public void setSizeName(String sizeName) {
        this.sizeName = sizeName;
    }

    public BigDecimal getExtraPrice() {
        return extraPrice;
    }

    public void setExtraPrice(BigDecimal extraPrice) {
        this.extraPrice = extraPrice;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
