package com.phuclong.controller;


import com.phuclong.dto.StockAdjustForm;
import com.phuclong.dto.StockImportForm;
import com.phuclong.entity.Ingredient;
import com.phuclong.entity.InventoryTransaction;
import com.phuclong.entity.InventoryTransactionType;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.InventoryService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Kho nguyên liệu cho nhân viên và quản lý: xem tồn, cảnh báo sắp hết, lập phiếu nhập kho, xem lịch sử.
 * Phiếu điều chỉnh (kiểm kê) và quản trị danh mục nguyên liệu chỉ dành cho quản lý (AdminInventoryController).
 */
@Controller
@RequestMapping("/staff/inventory")
public class StaffInventoryController {

    private final InventoryService inventoryService;

    public StaffInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /** Danh sách tồn kho; ?filter=low chỉ hiện nguyên liệu sắp hết / hết hàng. */
    @GetMapping
    public String list(@RequestParam(required = false) String filter,
                       @RequestParam(required = false) Integer ingredientId,
                       Model model) {
        List<Ingredient> all = inventoryService.findAllIngredients();
        boolean lowOnly = "low".equalsIgnoreCase(filter);
        List<Ingredient> shown = lowOnly
                ? all.stream().filter(i -> Boolean.TRUE.equals(i.getIsActive()) && !"OK".equals(i.getStockLevel())).toList()
                : all;
        model.addAttribute("ingredients", shown);
        model.addAttribute("lowOnly", lowOnly);
        model.addAttribute("totalCount", all.stream().filter(i -> Boolean.TRUE.equals(i.getIsActive())).count());
        model.addAttribute("lowCount", all.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsActive()) && "LOW".equals(i.getStockLevel())).count());
        model.addAttribute("outCount", all.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsActive()) && "OUT".equals(i.getStockLevel())).count());
        model.addAttribute("activeIngredients", inventoryService.findActiveIngredients());
        model.addAttribute("suppliers", inventoryService.findActiveSuppliers());
        StockImportForm importForm = new StockImportForm();
        importForm.setIngredientId(ingredientId);
        StockAdjustForm adjustForm = new StockAdjustForm();
        adjustForm.setIngredientId(ingredientId);
        model.addAttribute("importForm", importForm);
        model.addAttribute("adjustForm", adjustForm);
        return "staff/inventory";
    }

    /** Lập phiếu nhập kho. */
    @PostMapping("/import")
    public String importStock(@Valid @ModelAttribute("importForm") StockImportForm form, BindingResult binding,
                              Principal principal, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", binding.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/staff/inventory";
        }
        try {
            InventoryTransaction tx = inventoryService.importStock(form, principal.getName());
            redirect.addFlashAttribute("success", "Đã nhập " + InventoryService.fmt(tx.getQuantity()) + " "
                    + tx.getIngredient().getUnit() + " \"" + tx.getIngredient().getIngredientName()
                    + "\". Tồn mới: " + InventoryService.fmt(tx.getStockAfter()) + " " + tx.getIngredient().getUnit() + ".");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/staff/inventory";
    }

    /** Lịch sử phiếu kho có lọc theo nguyên liệu, loại phiếu, khoảng ngày. */
    @GetMapping("/history")
    public String history(@RequestParam(required = false) Integer ingredientId,
                          @RequestParam(required = false) String type,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        List<InventoryTransaction> rows;
        try {
            rows = inventoryService.history(ingredientId, type, from, to);
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            rows = List.of();
        }
        model.addAttribute("transactions", rows);
        model.addAttribute("limit", InventoryService.HISTORY_LIMIT);
        model.addAttribute("ingredients", inventoryService.findAllIngredients());
        model.addAttribute("types", InventoryTransactionType.values());
        model.addAttribute("ingredientId", ingredientId);
        model.addAttribute("type", type == null ? "" : type);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        return "staff/inventory-history";
    }
}
