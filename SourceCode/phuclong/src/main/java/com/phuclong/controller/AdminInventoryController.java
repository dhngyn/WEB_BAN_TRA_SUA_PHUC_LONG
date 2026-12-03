package com.phuclong.controller;


import com.phuclong.dto.IngredientForm;
import com.phuclong.dto.StockAdjustForm;
import com.phuclong.dto.SupplierForm;
import com.phuclong.entity.Ingredient;
import com.phuclong.entity.InventoryTransaction;
import com.phuclong.entity.Supplier;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.InventoryService;
import jakarta.validation.Valid;
import java.security.Principal;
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

/** Quản trị kho (chỉ MANAGER): danh mục nguyên liệu, nhà cung cấp, phiếu điều chỉnh kiểm kê. */
@Controller
@RequestMapping("/admin")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    public AdminInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // ---------------- KIỂM KÊ ----------------

    /** Phiếu điều chỉnh: nhập số đếm thực tế, hệ thống ghi chênh lệch. */
    @PostMapping("/inventory/adjust")
    public String adjust(@Valid @ModelAttribute("adjustForm") StockAdjustForm form, BindingResult binding,
                         Principal principal, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", binding.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/staff/inventory";
        }
        try {
            InventoryTransaction tx = inventoryService.adjustStock(form, principal.getName());
            String sign = tx.getQuantity().signum() > 0 ? "+" : "";
            redirect.addFlashAttribute("success", "Đã điều chỉnh \"" + tx.getIngredient().getIngredientName() + "\" "
                    + sign + InventoryService.fmt(tx.getQuantity()) + " " + tx.getIngredient().getUnit()
                    + ". Tồn mới: " + InventoryService.fmt(tx.getStockAfter()) + " " + tx.getIngredient().getUnit() + ".");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/staff/inventory";
    }

    // ---------------- NGUYÊN LIỆU & NHÀ CUNG CẤP ----------------

    @GetMapping("/ingredients")
    public String page(@RequestParam(required = false) Integer edit,
                       @RequestParam(required = false) Integer editSupplier,
                       Model model) {
        model.addAttribute("form", edit == null ? new IngredientForm() : inventoryService.getIngredientForm(edit));
        model.addAttribute("supplierForm", editSupplier == null ? new SupplierForm()
                : inventoryService.getSupplierForm(editSupplier));
        fillLists(model);
        return "admin/ingredients";
    }

    @PostMapping("/ingredients/save")
    public String saveIngredient(@Valid @ModelAttribute("form") IngredientForm form, BindingResult binding,
                                 Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                Ingredient i = inventoryService.saveIngredient(form);
                redirect.addFlashAttribute("success", "Đã lưu nguyên liệu \"" + i.getIngredientName() + "\""
                        + (form.getIngredientId() == null ? ". Lập phiếu nhập kho để có tồn ban đầu." : "."));
                return "redirect:/admin/ingredients";
            } catch (BusinessException ex) {
                binding.rejectValue(ex.getField() == null ? "ingredientName" : ex.getField(), "invalid", ex.getMessage());
            }
        }
        model.addAttribute("supplierForm", new SupplierForm());
        fillLists(model);
        return "admin/ingredients";
    }

    @PostMapping("/ingredients/{id}/toggle")
    public String toggleIngredient(@PathVariable Integer id, RedirectAttributes redirect) {
        Ingredient i = inventoryService.toggleIngredient(id);
        redirect.addFlashAttribute("success", (i.getIsActive() ? "Đã dùng lại " : "Đã ngừng dùng ")
                + "nguyên liệu \"" + i.getIngredientName() + "\".");
        return "redirect:/admin/ingredients";
    }

    @PostMapping("/suppliers/save")
    public String saveSupplier(@Valid @ModelAttribute("supplierForm") SupplierForm form, BindingResult binding,
                               Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            Supplier s = inventoryService.saveSupplier(form);
            redirect.addFlashAttribute("success", "Đã lưu nhà cung cấp \"" + s.getSupplierName() + "\".");
            return "redirect:/admin/ingredients";
        }
        model.addAttribute("form", new IngredientForm());
        fillLists(model);
        return "admin/ingredients";
    }

    @PostMapping("/suppliers/{id}/toggle")
    public String toggleSupplier(@PathVariable Integer id, RedirectAttributes redirect) {
        Supplier s = inventoryService.toggleSupplier(id);
        redirect.addFlashAttribute("success", (s.getIsActive() ? "Đã dùng lại " : "Đã ngừng hợp tác ")
                + "nhà cung cấp \"" + s.getSupplierName() + "\".");
        return "redirect:/admin/ingredients";
    }

    private void fillLists(Model model) {
        model.addAttribute("ingredients", inventoryService.findAllIngredients());
        model.addAttribute("suppliers", inventoryService.findAllSuppliers());
    }
}
