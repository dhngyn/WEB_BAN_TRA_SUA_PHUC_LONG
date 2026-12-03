package com.phuclong.repository;

import com.phuclong.entity.DeliveryPartner;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Truy cập bảng DeliveryPartners. */
public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Integer> {

    List<DeliveryPartner> findByIsActiveTrueOrderByPartnerIdAsc();

    List<DeliveryPartner> findAllByOrderByPartnerIdAsc();
}
