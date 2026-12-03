package com.phuclong.controller;

import com.phuclong.dto.CategoryForm;
import com.phuclong.entity.Category;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Quản trị danh mục: thêm / sửa / ẩn-hiện. Chỉ MANAGER. */
@Controller
@RequestMapping("/admin/categories")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** Danh sách + form; ?edit=ID để nạp danh mục cần sửa vào form. */
    @GetMapping
    public String list(@RequestParam(required = false) Integer edit, Model model) {
        model.addAttribute("form", edit == null ? new CategoryForm() : categoryService.getForm(edit));
        model.addAttribute("categories", categoryService.findAll());
        return "admin/categories";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") CategoryForm form, BindingResult binding,
                       Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                Category c = categoryService.save(form);
                redirect.addFlashAttribute("success", "Đã lưu danh mục \"" + c.getCategoryName() + "\".");
                return "redirect:/admin/categories";
            } catch (BusinessException ex) {
                binding.rejectValue(ex.getField() == null ? "categoryName" : ex.getField(), "invalid", ex.getMessage());
            }
        }
        model.addAttribute("categories", categoryService.findAll());
        return "admin/categories";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes redirect) {
        Category c = categoryService.toggleActive(id);
        redirect.addFlashAttribute("success", (c.getIsActive() ? "Đã hiện " : "Đã ẩn ")
                + "danh mục \"" + c.getCategoryName() + "\".");
        return "redirect:/admin/categories";
    }
}
