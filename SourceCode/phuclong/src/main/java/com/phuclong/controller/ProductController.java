package com.phuclong.controller;

import com.phuclong.dto.ProductResponse;
import com.phuclong.service.ProductService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API sản phẩm cho khách. */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /** GET /api/products?categoryId=1&keyword=tra - sản phẩm đang bán. */
    @GetMapping
    public List<ProductResponse> list(@RequestParam(required = false) Integer categoryId,
                                      @RequestParam(required = false) String keyword) {
        return productService.searchForCustomer(categoryId, keyword);
    }

    /** GET /api/products/{id} - chi tiết sản phẩm (404 nếu không tồn tại/ngừng bán). */
    @GetMapping("/{id}")
    public ProductResponse detail(@PathVariable Integer id) {
        return productService.getAvailableProduct(id);
    }
}
