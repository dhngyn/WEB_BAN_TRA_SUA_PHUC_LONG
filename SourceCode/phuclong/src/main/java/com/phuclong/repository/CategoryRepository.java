package com.phuclong.repository;

import com.phuclong.entity.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Truy cập bảng Categories. */
public interface CategoryRepository extends JpaRepository<Category, Integer> {

    /** Danh mục đang hoạt động, sắp theo mã. */
    List<Category> findByIsActiveTrueOrderByCategoryIdAsc();

    /** Toàn bộ danh mục (dùng cho trang quản trị). */
    List<Category> findAllByOrderByCategoryIdAsc();

    /** Kiểm tra trùng tên danh mục (không phân biệt hoa thường). */
    boolean existsByCategoryNameIgnoreCase(String categoryName);

    boolean existsByCategoryNameIgnoreCaseAndCategoryIdNot(String categoryName, Integer categoryId);
}
