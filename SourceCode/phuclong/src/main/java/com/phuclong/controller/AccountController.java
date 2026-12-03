package com.phuclong.controller;

import com.phuclong.config.AppUserPrincipal;
import com.phuclong.dto.OrderSummaryResponse;
import com.phuclong.service.OrderService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API cho khách hàng đã đăng nhập. */
@RestController
@RequestMapping("/api/me")
public class AccountController {

    private final OrderService orderService;

    public AccountController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** GET /api/me - thông tin để điền sẵn form checkout. */
    @GetMapping
    public Map<String, Object> me(@AuthenticationPrincipal AppUserPrincipal principal) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", principal.getUsername());
        m.put("fullName", principal.getFullName());
        m.put("phone", principal.getPhone());
        m.put("address", principal.getAddress());
        m.put("role", principal.getRole().name());
        return m;
    }

    /** GET /api/me/orders - lịch sử đơn của tài khoản. */
    @GetMapping("/orders")
    public List<OrderSummaryResponse> myOrders(@AuthenticationPrincipal AppUserPrincipal principal) {
        return orderService.getOrdersOfUser(principal.getUserId());
    }
}
