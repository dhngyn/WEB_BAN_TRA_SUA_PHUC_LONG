package com.phuclong.controller;

import com.phuclong.dto.ProductForm;
import com.phuclong.entity.Product;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.CategoryService;
import com.phuclong.service.FileStorageService;
import com.phuclong.service.ProductService;
import com.phuclong.service.RecipeService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Quản trị sản phẩm: thêm / sửa / ẩn-hiện (Người 5 - quản trị menu). Chỉ MANAGER. */
@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private static final Logger log = LoggerFactory.getLogger(AdminProductController.class);

    private final ProductService productService;
    private final CategoryService categoryService;
    private final FileStorageService fileStorageService;
    private final RecipeService recipeService;

    public AdminProductController(ProductService productService, CategoryService categoryService,
                                  FileStorageService fileStorageService, RecipeService recipeService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.fileStorageService = fileStorageService;
        this.recipeService = recipeService;
    }

    /** Danh sách sản phẩm (có lọc danh mục, tìm theo tên). */
    @GetMapping
    public String list(@RequestParam(required = false) Integer categoryId,
                       @RequestParam(required = false) String keyword, Model model) {
        model.addAttribute("products", productService.searchForAdmin(categoryId, keyword));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("recipeCounts", recipeService.recipeCountByProduct());
        return "admin/products";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ProductForm());
        model.addAttribute("categories", categoryService.findAll());
        return "admin/product-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("form", productService.getForm(id));
        model.addAttribute("categories", categoryService.findAll());
        return "admin/product-form";
    }

    /** Lưu sản phẩm; nếu có chọn file ảnh thì ảnh tải lên được ưu tiên hơn ô đường dẫn ảnh. */
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") ProductForm form, BindingResult binding,
                       @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                       Model model, RedirectAttributes redirect, Principal principal) {
        if (!binding.hasErrors()) {
            try {
                String uploaded = fileStorageService.storeProductImage(imageFile);
                if (uploaded != null) {
                    form.setImageUrl(uploaded);
                }
                Product saved = productService.save(form);
                log.info("{} lưu sản phẩm #{} - {}", principal.getName(), saved.getProductId(), saved.getProductName());
                redirect.addFlashAttribute("success", "Đã lưu sản phẩm \"" + saved.getProductName() + "\".");
                return "redirect:/admin/products";
            } catch (BusinessException ex) {
                if ("imageFile".equals(ex.getField()) || ex.getField() == null) {
                    model.addAttribute("error", ex.getMessage());
                } else {
                    binding.rejectValue(ex.getField(), "invalid", ex.getMessage());
                }
            }
        }
        model.addAttribute("categories", categoryService.findAll());
        return "admin/product-form";
    }

    /** Ẩn / hiện sản phẩm. */
    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes redirect, Principal principal) {
        Product p = productService.toggleAvailable(id);
        log.info("{} {} sản phẩm #{}", principal.getName(), p.getIsAvailable() ? "mở bán" : "ẩn", id);
        redirect.addFlashAttribute("success", (p.getIsAvailable() ? "Đã mở bán " : "Đã ẩn ")
                + "\"" + p.getProductName() + "\".");
        return "redirect:/admin/products";
    }
}
