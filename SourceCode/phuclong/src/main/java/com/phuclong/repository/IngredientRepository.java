package com.phuclong.repository;

import com.phuclong.entity.Ingredient;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng Ingredients. */
public interface IngredientRepository extends JpaRepository<Ingredient, Integer> {

    @Query("select i from Ingredient i left join fetch i.supplier order by i.ingredientName")
    List<Ingredient> findAllWithSupplier();

    List<Ingredient> findByIsActiveTrueOrderByIngredientNameAsc();

    boolean existsByIngredientNameIgnoreCase(String name);

    boolean existsByIngredientNameIgnoreCaseAndIngredientIdNot(String name, Integer id);

    /** Nguyên liệu đang dùng có tồn <= mức tối thiểu (gồm cả hết hàng). */
    @Query("select i from Ingredient i where i.isActive = true and i.stockQuantity <= i.minStock order by i.stockQuantity")
    List<Ingredient> findLowStock();

    /** Khóa dòng nguyên liệu khi nhập kho / kiểm kê. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Ingredient i where i.ingredientId = :id")
    Optional<Ingredient> findByIdForUpdate(@Param("id") Integer id);
}
