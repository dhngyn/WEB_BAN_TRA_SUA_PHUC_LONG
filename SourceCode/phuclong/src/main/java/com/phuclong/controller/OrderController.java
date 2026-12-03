package com.phuclong.controller;

import com.phuclong.config.AppUserPrincipal;
import com.phuclong.dto.CancelOrderRequest;
import com.phuclong.dto.OrderItemRequest;
import com.phuclong.dto.OrderPreviewResponse;
import com.phuclong.dto.OrderRequest;
import com.phuclong.dto.OrderResponse;
import com.phuclong.service.OrderService;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API đơn hàng phía khách (Người 4).
 * Mã HTTP: 201 tạo thành công, 400 dữ liệu sai, 404 sản phẩm/đơn không tồn tại.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** POST /api/orders - tạo đơn. Backend tự tính giá, bỏ qua mọi giá client gửi. */
    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderRequest request,
                                                @AuthenticationPrincipal AppUserPrincipal principal) {
        OrderResponse created = orderService.createOrder(request, principal);
        return ResponseEntity.created(URI.create("/api/orders/" + created.orderId())).body(created);
    }

    /** POST /api/orders/preview - tính lại giá giỏ hàng từ DB (không lưu). Body: {"items":[...]}. */
    @PostMapping("/preview")
    public OrderPreviewResponse preview(@Valid @RequestBody PreviewRequest request) {
        return orderService.previewOrder(request.items());
    }

    /** GET /api/orders/{id}?phone=09... - khách tra cứu đơn. */
    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id, @RequestParam(required = false) String phone,
                             @AuthenticationPrincipal AppUserPrincipal principal) {
        return orderService.getOrderForCustomer(id, phone, principal);
    }

    /** POST /api/orders/{id}/cancel - khách tự hủy khi đơn còn "Chờ xác nhận". */
    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, @Valid @RequestBody(required = false) CancelOrderRequest request,
                                @AuthenticationPrincipal AppUserPrincipal principal) {
        return orderService.cancelByCustomer(id, request, principal);
    }

    /** Body của API preview. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PreviewRequest(
            @NotEmpty(message = "Giỏ hàng đang trống.")
            List<@Valid OrderItemRequest> items) {
    }
}
