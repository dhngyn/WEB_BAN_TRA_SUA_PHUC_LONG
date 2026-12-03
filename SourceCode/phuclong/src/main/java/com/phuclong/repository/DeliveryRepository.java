package com.phuclong.repository;

import com.phuclong.entity.Delivery;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Truy cập bảng Deliveries. */
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    Optional<Delivery> findByOrderOrderId(Long orderId);
}
