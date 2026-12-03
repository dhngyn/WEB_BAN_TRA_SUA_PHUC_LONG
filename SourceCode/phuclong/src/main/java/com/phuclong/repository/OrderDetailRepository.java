package com.phuclong.repository;

import com.phuclong.entity.OrderDetail;
import com.phuclong.entity.OrderStatus;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng OrderDetails. */
public interface OrderDetailRepository extends JpaRepository<OrderDetail, Long> {

    /** Các dòng chi tiết của 1 đơn (kèm sản phẩm). */
    @Query("select d from OrderDetail d join fetch d.product where d.order.orderId = :orderId order by d.orderDetailId")
    List<OrderDetail> findByOrderIdWithProduct(@Param("orderId") Long orderId);

    /** Các dòng chi tiết của nhiều đơn cùng lúc (tránh truy vấn N+1). */
    @Query("select d from OrderDetail d join fetch d.product where d.order.orderId in :orderIds order by d.orderDetailId")
    List<OrderDetail> findByOrderIdsWithProduct(@Param("orderIds") List<Long> orderIds);

    long countByOrderOrderId(Long orderId);

    /**
     * Thống kê sản phẩm bán chạy: [ProductId, ProductName, tổng số lượng, tổng tiền]
     * chỉ tính đơn ở trạng thái {@code status} trong khoảng [from, to).
     */
    @Query("""
            select p.productId, p.productName, sum(d.quantity), sum(d.unitPrice * d.quantity)
            from OrderDetail d join d.product p join d.order o
            where o.status = :status and o.orderDate >= :fromDate and o.orderDate < :toDate
            group by p.productId, p.productName
            order by sum(d.quantity) desc, p.productName asc
            """)
    List<Object[]> topProducts(@Param("status") OrderStatus status,
                               @Param("fromDate") LocalDateTime fromDate,
                               @Param("toDate") LocalDateTime toDate);
}
