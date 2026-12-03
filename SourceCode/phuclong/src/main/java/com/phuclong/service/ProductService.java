package com.phuclong.service;

import com.phuclong.dto.ProductForm;
import com.phuclong.dto.ProductResponse;
import com.phuclong.entity.Category;
import com.phuclong.entity.Product;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Nghiệp vụ sản phẩm (menu). */
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryService categoryService;

    public ProductService(ProductRepository productRepository, CategoryService categoryService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
    }

    /**
     * Sản phẩm khách nhìn thấy (GET /api/products): đang bán và thuộc danh mục đang hoạt động.
     *
     * @param categoryId lọc theo danh mục (null = tất cả)
     * @param keyword    tìm theo tên (null/rỗng = bỏ qua)
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> searchForCustomer(Integer categoryId, String keyword) {
        return productRepository.searchForCustomer(categoryId, normalize(keyword)).stream()
                .map(ProductResponse::from)
                .toList();
    }

    /** Chi tiết 1 sản phẩm đang bán (GET /api/products/{id}); không bán => 404. */
    @Transactional(readOnly = true)
    public ProductResponse getAvailableProduct(Integer id) {
        Product p = productRepository.findById(id)
                .filter(x -> Boolean.TRUE.equals(x.getIsAvailable()))
                .filter(x -> Boolean.TRUE.equals(x.getCategory().getIsActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm mã " + id + " hoặc món đã ngừng bán."));
        return ProductResponse.from(p);
    }

    /** Danh sách cho trang quản trị (gồm cả món đang ẩn). */
    @Transactional(readOnly = true)
    public List<ProductResponse> searchForAdmin(Integer categoryId, String keyword) {
        return productRepository.searchForAdmin(categoryId, normalize(keyword)).stream()
                .map(ProductResponse::from)
                .toList();
    }

    /** Dữ liệu đổ vào form sửa sản phẩm. */
    @Transactional(readOnly = true)
    public ProductForm getForm(Integer id) {
        Product p = getEntity(id);
        ProductForm form = new ProductForm();
        form.setProductId(p.getProductId());
        form.setCategoryId(p.getCategory().getCategoryId());
        form.setProductName(p.getProductName());
        form.setDescription(p.getDescription());
        form.setPrice(p.getPrice());
        form.setImageUrl(p.getImageUrl());
        form.setIsAvailable(p.getIsAvailable());
        return form;
    }

    /**
     * Thêm mới hoặc cập nhật sản phẩm. Giá thay đổi KHÔNG ảnh hưởng đơn cũ
     * vì OrderDetails đã lưu UnitPrice tại thời điểm đặt.
     */
    @Transactional
    public Product save(ProductForm form) {
        Category category = categoryService.getEntity(form.getCategoryId());
        Product p = form.getProductId() == null ? new Product() : getEntity(form.getProductId());
        p.setCategory(category);
        p.setProductName(form.getProductName().trim());
        p.setDescription(form.getDescription() == null || form.getDescription().isBlank()
                ? null : form.getDescription().trim());
        p.setPrice(form.getPrice());
        p.setImageUrl(form.getImageUrl() == null || form.getImageUrl().isBlank()
                ? null : form.getImageUrl().trim());
        p.setIsAvailable(form.getIsAvailable() == null || form.getIsAvailable());
        return productRepository.save(p);
    }

    /** Ẩn/hiện sản phẩm (không xóa cứng). */
    @Transactional
    public Product toggleAvailable(Integer id) {
        Product p = getEntity(id);
        p.setIsAvailable(!Boolean.TRUE.equals(p.getIsAvailable()));
        return p;
    }

    @Transactional(readOnly = true)
    public Product getEntity(Integer id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm mã " + id + "."));
    }

    private static String normalize(String keyword) {
        return (keyword == null || keyword.isBlank()) ? null : keyword.trim();
    }
}
