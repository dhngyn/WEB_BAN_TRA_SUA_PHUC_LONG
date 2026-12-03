package com.phuclong.repository;

import com.phuclong.entity.Order;
import com.phuclong.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng Orders. */
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Đọc đơn và KHÓA dòng để cập nhật trạng thái.
     * Nếu 2 nhân viên bấm cùng lúc (hoặc bấm 2 lần), yêu cầu sau phải chờ yêu cầu trước
     * xong rồi mới đọc trạng thái mới => không chuyển trạng thái 2 lần.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.orderId = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    /** Danh sách đơn cho nhân viên: lọc trạng thái, khoảng ngày, từ khóa (mã đơn/tên/SĐT). */
    @Query("""
            select o from Order o
            where (:status is null or o.status = :status)
              and (:fromDate is null or o.orderDate >= :fromDate)
              and (:toDate is null or o.orderDate < :toDate)
              and (:keyword is null
                   or o.phone like concat('%', :keyword, '%')
                   or lower(o.customerName) like lower(concat('%', :keyword, '%'))
                   or cast(o.orderId as string) = :keyword)
            order by o.orderDate desc
            """)
    List<Order> searchForStaff(@Param("status") OrderStatus status,
                               @Param("fromDate") LocalDateTime fromDate,
                               @Param("toDate") LocalDateTime toDate,
                               @Param("keyword") String keyword);

    /** Các đơn theo nhiều trạng thái, cũ trước (dùng cho màn hình pha chế). */
    List<Order> findByStatusInOrderByOrderDateAsc(List<OrderStatus> statuses);

    /** Lịch sử đơn của 1 tài khoản khách. */
    List<Order> findByUserUserIdOrderByOrderDateDesc(Integer userId);

    /** Đơn trong khoảng thời gian [from, to) - dùng cho báo cáo. */
    List<Order> findByOrderDateGreaterThanEqualAndOrderDateLessThan(LocalDateTime from, LocalDateTime to);

    long countByStatus(OrderStatus status);
}
