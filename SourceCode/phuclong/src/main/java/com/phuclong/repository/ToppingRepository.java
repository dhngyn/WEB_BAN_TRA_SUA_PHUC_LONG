package com.phuclong.repository;

import com.phuclong.entity.Topping;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Truy cập bảng Toppings. */
public interface ToppingRepository extends JpaRepository<Topping, Integer> {

    List<Topping> findByIsAvailableTrueOrderByToppingIdAsc();

    /** Tất cả topping kèm nguyên liệu (trang quản trị). */
    @Query("select t from Topping t left join fetch t.ingredient order by t.toppingId")
    List<Topping> findAllByOrderByToppingIdAsc();
}
