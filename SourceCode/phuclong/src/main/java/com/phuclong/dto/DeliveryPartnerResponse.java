package com.phuclong.dto;

import com.phuclong.entity.DeliveryPartner;

/** Đối tác giao hàng đang hoạt động. */
public record DeliveryPartnerResponse(Integer partnerId, String partnerName, String partnerType, String partnerTypeLabel) {

    public static DeliveryPartnerResponse from(DeliveryPartner p) {
        return new DeliveryPartnerResponse(p.getPartnerId(), p.getPartnerName(),
                p.getPartnerType().name(), p.getPartnerType().getLabel());
    }
}
