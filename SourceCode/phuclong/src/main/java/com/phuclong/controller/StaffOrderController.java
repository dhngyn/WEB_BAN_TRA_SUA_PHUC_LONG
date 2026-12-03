package com.phuclong.controller;

import com.phuclong.dto.DeliveryPartnerResponse;
import com.phuclong.dto.OrderResponse;
import com.phuclong.dto.OrderStatsResponse;
import com.phuclong.dto.OrderSummaryResponse;
import com.phuclong.dto.StatusUpdateRequest;
import com.phuclong.service.OptionService;
import com.phuclong.service.OrderService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API cho nhân viên xử lý đơn (Người 4). Yêu cầu quyền STAFF hoặc MANAGER. */
@RestController
@RequestMapping("/api/staff")
public class StaffOrderController {

    private final OrderService orderService;
    private final OptionService optionService;

    public StaffOrderController(OrderService orderService, OptionService optionService) {
        this.orderService = orderService;
        this.optionService = optionService;
    }

    /** GET /api/staff/orders?status=PENDING&date=2026-11-18&keyword=090 */
    @GetMapping("/orders")
    public List<OrderSummaryResponse> list(@RequestParam(required = false) String status,
                                           @RequestParam(required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                           @RequestParam(required = false) String keyword) {
        return orderService.searchForStaff(status, date, keyword);
    }

    /** GET /api/staff/orders/stats - số liệu dashboard. */
    @GetMapping("/orders/stats")
    public OrderStatsResponse stats() {
        return orderService.getStats();
    }

    /** GET /api/staff/orders/kitchen - đơn cho màn hình pha chế. */
    @GetMapping("/orders/kitchen")
    public List<OrderResponse> kitchen() {
        return orderService.getKitchenOrders();
    }

    /** GET /api/staff/orders/{id} - chi tiết đơn. */
    @GetMapping("/orders/{id}")
    public OrderResponse detail(@PathVariable Long id) {
        return orderService.getOrderDetail(id);
    }

    /** PATCH /api/staff/orders/{id}/status - body {"status":"PREPARING"}. */
    @PatchMapping("/orders/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request,
                                      Principal principal) {
        return orderService.updateStatus(id, request, principal.getName());
    }

    /** GET /api/staff/delivery-partners - đối tác giao đang hoạt động. */
    @GetMapping("/delivery-partners")
    public List<DeliveryPartnerResponse> partners() {
        return optionService.findActivePartners();
    }
}
