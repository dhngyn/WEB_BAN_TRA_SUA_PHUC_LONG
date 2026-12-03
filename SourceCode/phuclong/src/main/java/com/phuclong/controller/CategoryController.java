package com.phuclong.controller;

import com.phuclong.dto.CategoryResponse;
import com.phuclong.service.CategoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API danh mục cho khách. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** GET /api/categories - danh mục đang hoạt động. */
    @GetMapping
    public List<CategoryResponse> list() {
        return categoryService.findActive();
    }
}
