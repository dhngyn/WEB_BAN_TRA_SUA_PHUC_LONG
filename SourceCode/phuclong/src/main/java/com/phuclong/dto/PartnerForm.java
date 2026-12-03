package com.phuclong.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Form thêm/sửa đối tác giao hàng. */
public class PartnerForm {

    private Integer partnerId;

    @NotBlank(message = "Vui lòng nhập tên đối tác.")
    @Size(max = 100, message = "Tên đối tác tối đa 100 ký tự.")
    private String partnerName;

    @NotNull(message = "Vui lòng chọn loại đối tác.")
    private String partnerType = "INTERNAL";

    @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại phải gồm 10-11 chữ số và bắt đầu bằng 0.")
    private String contactPhone;

    private Boolean isActive = Boolean.TRUE;

    public Integer getPartnerId() {
        return partnerId;
    }

    public void setPartnerId(Integer partnerId) {
        this.partnerId = partnerId;
    }

    public String getPartnerName() {
        return partnerName;
    }

    public void setPartnerName(String partnerName) {
        this.partnerName = partnerName;
    }

    public String getPartnerType() {
        return partnerType;
    }

    public void setPartnerType(String partnerType) {
        this.partnerType = partnerType;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
