package com.phuclong.controller;

import com.phuclong.dto.PartnerForm;
import com.phuclong.dto.SizeForm;
import com.phuclong.dto.ToppingForm;
import com.phuclong.entity.DeliveryPartner;
import com.phuclong.entity.PartnerType;
import com.phuclong.entity.Size;
import com.phuclong.entity.Topping;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.InventoryService;
import com.phuclong.service.OptionService;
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

/** Quản trị size, topping, đối tác giao hàng (một trang). Chỉ MANAGER. */
@Controller
@RequestMapping("/admin/options")
public class AdminOptionController {

    private final OptionService optionService;
    private final InventoryService inventoryService;

    public AdminOptionController(OptionService optionService, InventoryService inventoryService) {
        this.optionService = optionService;
        this.inventoryService = inventoryService;
    }

    /**
     * Trang tùy chọn. Tham số editSize / editTopping / editPartner nạp bản ghi cần sửa vào form tương ứng.
     */
    @GetMapping
    public String page(@RequestParam(required = false) Integer editSize,
                       @RequestParam(required = false) Integer editTopping,
                       @RequestParam(required = false) Integer editPartner,
                       Model model) {
        model.addAttribute("sizeForm", editSize == null ? new SizeForm() : toForm(optionService.getSize(editSize)));
        model.addAttribute("toppingForm", editTopping == null ? new ToppingForm()
                : toForm(optionService.getTopping(editTopping)));
        model.addAttribute("partnerForm", editPartner == null ? new PartnerForm()
                : toForm(optionService.getPartner(editPartner)));
        fillLists(model);
        return "admin/options";
    }

    // ---------------- SIZE ----------------
    @PostMapping("/sizes/save")
    public String saveSize(@Valid @ModelAttribute("sizeForm") SizeForm form, BindingResult binding,
                           Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                Size s = optionService.saveSize(form);
                redirect.addFlashAttribute("success", "Đã lưu size " + s.getSizeName() + ".");
                return "redirect:/admin/options";
            } catch (BusinessException ex) {
                binding.rejectValue(ex.getField() == null ? "sizeName" : ex.getField(), "invalid", ex.getMessage());
            }
        }
        model.addAttribute("toppingForm", new ToppingForm());
        model.addAttribute("partnerForm", new PartnerForm());
        fillLists(model);
        return "admin/options";
    }

    @PostMapping("/sizes/{id}/toggle")
    public String toggleSize(@PathVariable Integer id, RedirectAttributes redirect) {
        Size s = optionService.toggleSize(id);
        redirect.addFlashAttribute("success", (s.getIsActive() ? "Đã bật " : "Đã tắt ") + "size " + s.getSizeName() + ".");
        return "redirect:/admin/options";
    }

    // ---------------- TOPPING ----------------
    @PostMapping("/toppings/save")
    public String saveTopping(@Valid @ModelAttribute("toppingForm") ToppingForm form, BindingResult binding,
                              Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                Topping t = optionService.saveTopping(form);
                redirect.addFlashAttribute("success", "Đã lưu topping \"" + t.getToppingName() + "\".");
                return "redirect:/admin/options";
            } catch (BusinessException ex) {
                binding.rejectValue(ex.getField() == null ? "toppingName" : ex.getField(), "invalid", ex.getMessage());
            }
        }
        model.addAttribute("sizeForm", new SizeForm());
        model.addAttribute("partnerForm", new PartnerForm());
        fillLists(model);
        return "admin/options";
    }

    @PostMapping("/toppings/{id}/toggle")
    public String toggleTopping(@PathVariable Integer id, RedirectAttributes redirect) {
        Topping t = optionService.toggleTopping(id);
        redirect.addFlashAttribute("success", (t.getIsAvailable() ? "Đã mở bán " : "Đã tạm ngưng ")
                + "topping \"" + t.getToppingName() + "\".");
        return "redirect:/admin/options";
    }

    // ---------------- ĐỐI TÁC GIAO HÀNG ----------------
    @PostMapping("/partners/save")
    public String savePartner(@Valid @ModelAttribute("partnerForm") PartnerForm form, BindingResult binding,
                              Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                DeliveryPartner p = optionService.savePartner(form);
                redirect.addFlashAttribute("success", "Đã lưu đối tác \"" + p.getPartnerName() + "\".");
                return "redirect:/admin/options";
            } catch (BusinessException ex) {
                binding.rejectValue(ex.getField() == null ? "partnerName" : ex.getField(), "invalid", ex.getMessage());
            }
        }
        model.addAttribute("sizeForm", new SizeForm());
        model.addAttribute("toppingForm", new ToppingForm());
        fillLists(model);
        return "admin/options";
    }

    @PostMapping("/partners/{id}/toggle")
    public String togglePartner(@PathVariable Integer id, RedirectAttributes redirect) {
        DeliveryPartner p = optionService.togglePartner(id);
        redirect.addFlashAttribute("success", (p.getIsActive() ? "Đã bật " : "Đã tắt ")
                + "đối tác \"" + p.getPartnerName() + "\".");
        return "redirect:/admin/options";
    }

    // ---------------- Hỗ trợ ----------------
    private void fillLists(Model model) {
        model.addAttribute("sizes", optionService.findAllSizes());
        model.addAttribute("toppings", optionService.findAllToppings());
        model.addAttribute("partners", optionService.findAllPartners());
        model.addAttribute("partnerTypes", PartnerType.values());
        model.addAttribute("ingredients", inventoryService.findAllIngredients());
    }

    private static SizeForm toForm(Size s) {
        SizeForm f = new SizeForm();
        f.setSizeId(s.getSizeId());
        f.setSizeName(s.getSizeName());
        f.setExtraPrice(s.getExtraPrice());
        f.setSortOrder(s.getSortOrder());
        f.setIsActive(s.getIsActive());
        return f;
    }

    private static ToppingForm toForm(Topping t) {
        ToppingForm f = new ToppingForm();
        f.setToppingId(t.getToppingId());
        f.setToppingName(t.getToppingName());
        f.setPrice(t.getPrice());
        f.setIsAvailable(t.getIsAvailable());
        f.setIngredientId(t.getIngredient() == null ? null : t.getIngredient().getIngredientId());
        f.setIngredientQuantity(t.getIngredientQuantity() == null ? null : InventoryService.plain(t.getIngredientQuantity()));
        return f;
    }

    private static PartnerForm toForm(DeliveryPartner p) {
        PartnerForm f = new PartnerForm();
        f.setPartnerId(p.getPartnerId());
        f.setPartnerName(p.getPartnerName());
        f.setPartnerType(p.getPartnerType().name());
        f.setContactPhone(p.getContactPhone());
        f.setIsActive(p.getIsActive());
        return f;
    }
}
