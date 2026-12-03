package com.phuclong.repository;

import com.phuclong.entity.InventoryTransaction;
import com.phuclong.entity.InventoryTransactionType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng InventoryTransactions (phiếu kho). */
public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    /** Đơn đã có phiếu xuất kho chưa (chống trừ kho 2 lần). */
    boolean existsByOrderOrderIdAndTransactionType(Long orderId, InventoryTransactionType type);

    List<InventoryTransaction> findByOrderOrderIdOrderByTransactionIdAsc(Long orderId);

    /** Lịch sử phiếu kho có lọc; tham số null = bỏ qua điều kiện đó. */
    @Query("""
            select t from InventoryTransaction t
            join fetch t.ingredient
            left join fetch t.supplier
            left join fetch t.order
            where (:ingredientId is null or t.ingredient.ingredientId = :ingredientId)
              and (:type is null or t.transactionType = :type)
              and (:from is null or t.createdAt >= :from)
              and (:to is null or t.createdAt < :to)
            order by t.createdAt desc, t.transactionId desc
            """)
    List<InventoryTransaction> search(@Param("ingredientId") Integer ingredientId,
                                      @Param("type") InventoryTransactionType type,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to,
                                      Pageable pageable);
}
