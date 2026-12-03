package com.phuclong.controller;

import com.phuclong.service.CategoryService;
import com.phuclong.service.ProductService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Trang chủ (Người 1): route GET / và trang báo không đủ quyền. */
@Controller
public class HomeController {

    private final CategoryService categoryService;
    private final ProductService productService;

    public HomeController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    /** Trang chủ: banner + danh mục + vài món nổi bật (lấy từ DB). */
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("categories", categoryService.findActive());
        model.addAttribute("featured", productService.searchForCustomer(null, null).stream().limit(8).toList());
        return "customer/home";
    }

    /** Trang báo lỗi 403 khi người dùng đã đăng nhập nhưng không đủ quyền. */
    @GetMapping("/access-denied")
    public String accessDenied(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "access-denied";
    }
}
