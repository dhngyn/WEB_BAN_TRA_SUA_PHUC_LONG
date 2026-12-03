package com.phuclong.repository;

import com.phuclong.entity.ProductRecipe;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng ProductRecipes (công thức pha chế). */
public interface ProductRecipeRepository extends JpaRepository<ProductRecipe, Integer> {

    @Query("""
            select r from ProductRecipe r
            join fetch r.ingredient join fetch r.size
            where r.product.productId in :productIds
            order by r.product.productId, r.size.sortOrder, r.ingredient.ingredientName
            """)
    List<ProductRecipe> findByProductIds(@Param("productIds") Collection<Integer> productIds);

    @Query("""
            select r from ProductRecipe r
            join fetch r.ingredient join fetch r.size
            where r.product.productId = :productId
            order by r.ingredient.ingredientName, r.size.sortOrder
            """)
    List<ProductRecipe> findByProductId(@Param("productId") Integer productId);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("delete from ProductRecipe r where r.product.productId = :productId")
    int deleteByProductId(@Param("productId") Integer productId);

    /** Số dòng công thức của từng món (để hiện "chưa có công thức" ở trang quản trị). */
    @Query("select r.product.productId, count(r) from ProductRecipe r group by r.product.productId")
    List<Object[]> countByProduct();
}
