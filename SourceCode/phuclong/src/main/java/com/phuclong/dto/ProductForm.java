package com.phuclong.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Form thêm/sửa sản phẩm (trang quản trị). */
public class ProductForm {

    private Integer productId;

    @NotNull(message = "Vui lòng chọn danh mục.")
    private Integer categoryId;

    @NotBlank(message = "Vui lòng nhập tên sản phẩm.")
    @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự.")
    private String productName;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự.")
    private String description;

    @NotNull(message = "Vui lòng nhập giá.")
    @DecimalMin(value = "0", message = "Giá không được âm.")
    @DecimalMax(value = "9999999999", message = "Giá quá lớn.")
    private BigDecimal price;

    @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự.")
    private String imageUrl;

    private Boolean isAvailable = Boolean.TRUE;

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Boolean getIsAvailable() {
        return isAvailable;
    }

    public void setIsAvailable(Boolean isAvailable) {
        this.isAvailable = isAvailable;
    }
}
