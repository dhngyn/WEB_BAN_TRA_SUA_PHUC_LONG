package com.phuclong.repository;

import com.phuclong.entity.OrderDetailTopping;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng OrderDetailToppings. */
public interface OrderDetailToppingRepository extends JpaRepository<OrderDetailTopping, Long> {

    /** Topping của nhiều dòng chi tiết cùng lúc. */
    @Query("select t from OrderDetailTopping t where t.orderDetail.orderDetailId in :detailIds order by t.orderDetailToppingId")
    List<OrderDetailTopping> findByOrderDetailIds(@Param("detailIds") List<Long> detailIds);
}
