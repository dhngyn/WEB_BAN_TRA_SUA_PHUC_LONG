package com.phuclong.controller;

import com.phuclong.service.InventoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Các trang khu vực nhân viên (Người 5). Dữ liệu tải bằng staff.js qua API. */
@Controller
@RequestMapping("/staff")
public class StaffPageController {

    private final InventoryService inventoryService;

    public StaffPageController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping({"", "/"})
    public String index() {
        return "redirect:/staff/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("lowStock", inventoryService.findLowStock());
        return "staff/dashboard";
    }

    /** Trang đơn hàng; ?status=PENDING để mở sẵn tab trạng thái. */
    @GetMapping("/orders")
    public String orders(@RequestParam(required = false) String status, Model model) {
        model.addAttribute("initialStatus", status == null ? "" : status);
        return "staff/orders";
    }

    @GetMapping("/kitchen")
    public String kitchen() {
        return "staff/kitchen";
    }

    /** Chỉ MANAGER (cấu hình trong SecurityConfig). */
    @GetMapping("/reports")
    public String reports() {
        return "staff/reports";
    }
}
