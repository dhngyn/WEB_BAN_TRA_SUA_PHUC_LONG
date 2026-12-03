package com.phuclong.controller;

import com.phuclong.service.CategoryService;
import com.phuclong.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import com.phuclong.dto.CategoryResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Các trang khách hàng (Người 3). Trang chỉ render khung HTML;
 * dữ liệu menu, giỏ hàng, đơn hàng được JavaScript tải qua API (fetch).
 */
@Controller
@RequestMapping("/customer")
public class CustomerPageController {

    private final ProductService productService;
    private final CategoryService categoryService;

    public CustomerPageController(ProductService productService, CategoryService categoryService) {
        this.productService = productService;
        this.categoryService = categoryService;
    }

    @GetMapping({"", "/", "/home"})
    public String home() {
        return "redirect:/";
    }

    /** Trang menu - danh sách món tải từ GET /api/products. */
    @GetMapping("/menu")
    public String menu(@RequestParam(required = false) Integer categoryId,
                       @RequestParam(required = false) String keyword, Model model) {
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "customer/menu";
    }

    /** Trang chi tiết món: chọn size, đá, đường, topping. 404 nếu món không bán. */
    @GetMapping("/products/{id}")
    public String productDetail(@PathVariable Integer id, Model model) {
        model.addAttribute("product", productService.getAvailableProduct(id));
        return "customer/product-detail";
    }

    @GetMapping("/cart")
    public String cart() {
        return "customer/cart";
    }

    @GetMapping("/checkout")
    public String checkout() {
        return "customer/checkout";
    }

    /** Tra cứu đơn bằng mã đơn + số điện thoại. */
    @GetMapping("/orders/track")
    public String track(@RequestParam(required = false) Long orderId,
                        @RequestParam(required = false) String phone, Model model) {
        model.addAttribute("orderId", orderId);
        model.addAttribute("phone", phone == null ? "" : phone);
        return "customer/track-order";
    }

    /** Lịch sử đơn của khách đã đăng nhập. */
    @GetMapping("/account/orders")
    public String myOrders() {
        return "customer/my-orders";
    }

    /** Dùng cho bộ lọc danh mục trên trang menu khi render server-side. */
    @ModelAttribute("menuCategories")
    public List<CategoryResponse> menuCategories() {
        return categoryService.findActive();
    }
}
