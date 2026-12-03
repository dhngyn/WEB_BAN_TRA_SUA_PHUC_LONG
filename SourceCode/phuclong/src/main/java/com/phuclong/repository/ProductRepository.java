package com.phuclong.repository;

import com.phuclong.entity.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Truy cập bảng Products. */
public interface ProductRepository extends JpaRepository<Product, Integer> {

    /** Sản phẩm đang bán (đúng gợi ý trong tài liệu). */
    List<Product> findByIsAvailableTrue();

    /** Sản phẩm đang bán theo danh mục (đúng gợi ý trong tài liệu). */
    List<Product> findByCategoryCategoryIdAndIsAvailableTrue(Integer categoryId);

    /**
     * Sản phẩm khách nhìn thấy: đang bán + danh mục đang hoạt động,
     * lọc thêm theo danh mục và từ khóa (tham số null = bỏ qua điều kiện).
     */
    @Query("""
            select p from Product p join fetch p.category c
            where p.isAvailable = true and c.isActive = true
              and (:categoryId is null or c.categoryId = :categoryId)
              and (:keyword is null or lower(p.productName) like lower(concat('%', :keyword, '%')))
            order by c.categoryId asc, p.productId asc
            """)
    List<Product> searchForCustomer(@Param("categoryId") Integer categoryId,
                                    @Param("keyword") String keyword);

    /** Danh sách cho trang quản trị: tất cả sản phẩm, có thể lọc. */
    @Query("""
            select p from Product p join fetch p.category c
            where (:categoryId is null or c.categoryId = :categoryId)
              and (:keyword is null or lower(p.productName) like lower(concat('%', :keyword, '%')))
            order by c.categoryId asc, p.productId asc
            """)
    List<Product> searchForAdmin(@Param("categoryId") Integer categoryId,
                                 @Param("keyword") String keyword);

    long countByCategoryCategoryId(Integer categoryId);
}
