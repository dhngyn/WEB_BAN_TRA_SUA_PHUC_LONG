package com.phuclong.controller;

import com.phuclong.config.AppUserPrincipal;
import com.phuclong.dto.RegisterForm;
import com.phuclong.exception.BusinessException;
import com.phuclong.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Đăng nhập / đăng ký. Xử lý POST /login do Spring Security đảm nhận. */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal AppUserPrincipal principal) {
        if (principal != null) {
            return principal.isStaff() ? "redirect:/staff/dashboard" : "redirect:/customer/menu";
        }
        return "customer/login";
    }

    @GetMapping("/register")
    public String registerForm(@AuthenticationPrincipal AppUserPrincipal principal, Model model) {
        if (principal != null) {
            return "redirect:/";
        }
        model.addAttribute("form", new RegisterForm());
        return "customer/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult binding,
                           RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                userService.registerCustomer(form);
                redirect.addFlashAttribute("success", "Đăng ký thành công! Vui lòng đăng nhập.");
                return "redirect:/login";
            } catch (BusinessException ex) {
                binding.rejectValue(ex.getField() == null ? "username" : ex.getField(), "invalid", ex.getMessage());
            }
        }
        return "customer/register";
    }
}
