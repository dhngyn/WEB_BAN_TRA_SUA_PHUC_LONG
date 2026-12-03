package com.phuclong.service;

import com.phuclong.dto.CategoryForm;
import com.phuclong.dto.CategoryResponse;
import com.phuclong.entity.Category;
import com.phuclong.exception.BusinessException;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.CategoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Nghiệp vụ danh mục sản phẩm. */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** Danh mục đang hoạt động cho khách (GET /api/categories). */
    @Transactional(readOnly = true)
    public List<CategoryResponse> findActive() {
        return categoryRepository.findByIsActiveTrueOrderByCategoryIdAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    /** Toàn bộ danh mục cho trang quản trị. */
    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAllByOrderByCategoryIdAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    /** Lấy dữ liệu đổ vào form sửa. */
    @Transactional(readOnly = true)
    public CategoryForm getForm(Integer id) {
        Category c = getEntity(id);
        CategoryForm form = new CategoryForm();
        form.setCategoryId(c.getCategoryId());
        form.setCategoryName(c.getCategoryName());
        form.setDescription(c.getDescription());
        form.setIsActive(c.getIsActive());
        return form;
    }

    /** Thêm mới (categoryId null) hoặc cập nhật danh mục. */
    @Transactional
    public Category save(CategoryForm form) {
        String name = form.getCategoryName().trim();
        boolean duplicated = form.getCategoryId() == null
                ? categoryRepository.existsByCategoryNameIgnoreCase(name)
                : categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot(name, form.getCategoryId());
        if (duplicated) {
            throw new BusinessException("categoryName", "Tên danh mục đã tồn tại.");
        }
        Category c = form.getCategoryId() == null ? new Category() : getEntity(form.getCategoryId());
        c.setCategoryName(name);
        c.setDescription(blankToNull(form.getDescription()));
        c.setIsActive(form.getIsActive() == null || form.getIsActive());
        return categoryRepository.save(c);
    }

    /** Ẩn/hiện danh mục (không xóa cứng vì sản phẩm và đơn cũ đang tham chiếu). */
    @Transactional
    public Category toggleActive(Integer id) {
        Category c = getEntity(id);
        c.setIsActive(!Boolean.TRUE.equals(c.getIsActive()));
        return c;
    }

    @Transactional(readOnly = true)
    public Category getEntity(Integer id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục mã " + id + "."));
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
