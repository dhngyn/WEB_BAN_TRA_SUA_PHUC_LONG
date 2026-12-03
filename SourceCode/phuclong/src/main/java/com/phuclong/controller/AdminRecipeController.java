package com.phuclong.controller;

import com.phuclong.dto.RecipeForm;
import com.phuclong.entity.Product;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.InventoryService;
import com.phuclong.service.RecipeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Sửa công thức pha chế (định lượng nguyên liệu theo size) của 1 món. Chỉ MANAGER. */
@Controller
@RequestMapping("/admin/products/{id}/recipe")
public class AdminRecipeController {

    private final RecipeService recipeService;
    private final InventoryService inventoryService;

    public AdminRecipeController(RecipeService recipeService, InventoryService inventoryService) {
        this.recipeService = recipeService;
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public String page(@PathVariable Integer id, Model model) {
        model.addAttribute("form", recipeService.getForm(id));
        fill(id, model);
        return "admin/recipe";
    }

    @PostMapping
    public String save(@PathVariable Integer id, @ModelAttribute("form") RecipeForm form,
                       Model model, RedirectAttributes redirect) {
        try {
            int lines = recipeService.saveRecipe(id, form);
            Product p = recipeService.getProduct(id);
            redirect.addFlashAttribute("success", lines == 0
                    ? "Đã xóa công thức của \"" + p.getProductName() + "\" (món này sẽ không trừ kho)."
                    : "Đã lưu công thức \"" + p.getProductName() + "\" (" + lines + " dòng định lượng).");
            return "redirect:/admin/products/" + id + "/recipe";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            recipeService.addBlankRows(form);
            fill(id, model);
            return "admin/recipe";
        }
    }

    private void fill(Integer id, Model model) {
        model.addAttribute("product", recipeService.getProduct(id));
        model.addAttribute("sizes", recipeService.recipeSizes());
        model.addAttribute("ingredients", inventoryService.findAllIngredients());
    }
}
