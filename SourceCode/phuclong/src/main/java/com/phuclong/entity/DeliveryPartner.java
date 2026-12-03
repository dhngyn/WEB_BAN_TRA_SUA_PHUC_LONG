package com.phuclong.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Nationalized;

/** Ánh xạ bảng DeliveryPartners - đơn vị giao hàng (chỉ ghi nhận thủ công). */
@Entity
@Table(name = "DeliveryPartners")
public class DeliveryPartner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PartnerId")
    private Integer partnerId;

    @Nationalized
    @Column(name = "PartnerName", nullable = false, length = 100)
    private String partnerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "PartnerType", nullable = false, length = 20)
    private PartnerType partnerType = PartnerType.INTERNAL;

    @Column(name = "ContactPhone", length = 20)
    private String contactPhone;

    @Column(name = "IsActive", nullable = false)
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

    public PartnerType getPartnerType() {
        return partnerType;
    }

    public void setPartnerType(PartnerType partnerType) {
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
