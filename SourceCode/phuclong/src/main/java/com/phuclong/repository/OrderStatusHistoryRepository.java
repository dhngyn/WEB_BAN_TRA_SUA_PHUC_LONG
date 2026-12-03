package com.phuclong.repository;

import com.phuclong.entity.OrderStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Truy cập bảng OrderStatusHistory. */
public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {

    List<OrderStatusHistory> findByOrderOrderIdOrderByChangedAtAscHistoryIdAsc(Long orderId);
}
