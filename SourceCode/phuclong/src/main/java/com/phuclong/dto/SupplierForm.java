package com.phuclong.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Form thêm/sửa nhà cung cấp. */
public class SupplierForm {

    private Integer supplierId;

    @NotBlank(message = "Vui lòng nhập tên nhà cung cấp.")
    @Size(max = 150, message = "Tên nhà cung cấp tối đa 150 ký tự.")
    private String supplierName;

    @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại phải gồm 10-11 chữ số và bắt đầu bằng 0.")
    private String phone;

    @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự.")
    private String address;

    private Boolean isActive = Boolean.TRUE;

    public Integer getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Integer supplierId) {
        this.supplierId = supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
