package com.phuclong.controller;

import com.phuclong.dto.StaffAccountForm;
import com.phuclong.entity.User;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.UserService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Quản trị tài khoản: xem danh sách, tạo nhân viên/quản lý, khóa/mở khóa. Chỉ MANAGER. */
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.findAll());
        model.addAttribute("form", new StaffAccountForm());
        return "admin/users";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("form") StaffAccountForm form, BindingResult binding,
                         Model model, RedirectAttributes redirect, Principal principal) {
        if (!binding.hasErrors()) {
            try {
                User u = userService.createStaffAccount(form, principal.getName());
                redirect.addFlashAttribute("success", "Đã tạo tài khoản " + u.getUsername()
                        + " (" + u.getRole().getLabel() + ").");
                return "redirect:/admin/users";
            } catch (BusinessException ex) {
                binding.rejectValue(ex.getField() == null ? "username" : ex.getField(), "invalid", ex.getMessage());
            }
        }
        model.addAttribute("users", userService.findAll());
        return "admin/users";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes redirect, Principal principal) {
        try {
            User u = userService.toggleActive(id, principal.getName());
            redirect.addFlashAttribute("success", (u.getIsActive() ? "Đã mở khóa " : "Đã khóa ")
                    + "tài khoản " + u.getUsername() + ".");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }
}
