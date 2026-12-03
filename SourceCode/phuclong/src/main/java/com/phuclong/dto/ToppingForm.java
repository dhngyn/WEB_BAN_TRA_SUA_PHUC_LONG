package com.phuclong.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Form thêm/sửa topping. */
public class ToppingForm {

    private Integer toppingId;

    @NotBlank(message = "Vui lòng nhập tên topping.")
    @Size(max = 100, message = "Tên topping tối đa 100 ký tự.")
    private String toppingName;

    @NotNull(message = "Vui lòng nhập giá.")
    @DecimalMin(value = "0", message = "Giá không được âm.")
    private BigDecimal price;

    private Boolean isAvailable = Boolean.TRUE;

    /** Nguyên liệu trừ kho cho 1 phần topping (để trống = không quản lý tồn kho). */
    private Integer ingredientId;

    @DecimalMin(value = "0.01", message = "Định lượng phải lớn hơn 0.")
    private BigDecimal ingredientQuantity;

    public Integer getToppingId() {
        return toppingId;
    }

    public void setToppingId(Integer toppingId) {
        this.toppingId = toppingId;
    }

    public String getToppingName() {
        return toppingName;
    }

    public void setToppingName(String toppingName) {
        this.toppingName = toppingName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Boolean getIsAvailable() {
        return isAvailable;
    }

    public void setIsAvailable(Boolean isAvailable) {
        this.isAvailable = isAvailable;
    }

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public BigDecimal getIngredientQuantity() {
        return ingredientQuantity;
    }

    public void setIngredientQuantity(BigDecimal ingredientQuantity) {
        this.ingredientQuantity = ingredientQuantity;
    }
}
