package com.phuclong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.phuclong.dto.OrderItemRequest;
import com.phuclong.dto.OrderRequest;
import com.phuclong.dto.OrderResponse;
import com.phuclong.dto.StatusUpdateRequest;
import com.phuclong.exception.BusinessException;
import com.phuclong.exception.InvalidStatusTransitionException;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.OrderDetailRepository;
import com.phuclong.repository.OrderRepository;
import com.phuclong.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Kiểm thử nghiệp vụ đơn hàng (Người 4) - chạy trên H2, mỗi test tự rollback. */
@SpringBootTest
@Transactional
class OrderServiceTest {

    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderDetailRepository orderDetailRepository;

    private static OrderRequest request(String method, List<OrderItemRequest> items) {
        return new OrderRequest("Nguyễn Văn Test", "0912345678", method, "Thủ Đức, TP.HCM", "Ít đá", items);
    }

    private static OrderItemRequest item(int productId, int qty) {
        return new OrderItemRequest(productId, qty, null, null, null, List.of());
    }

    private static StatusUpdateRequest status(String s) {
        return new StatusUpdateRequest(s, null, null, null, null, null);
    }

    @Test
    @DisplayName("TC04 - Đặt đơn hợp lệ 2 sản phẩm: tạo 1 Orders + 2 OrderDetails, tổng tiền do backend tính")
    void createValidOrder() {
        long before = orderRepository.count();
        OrderResponse r = orderService.createOrder(request("DELIVERY", List.of(item(1, 2), item(3, 1))), null);

        assertThat(orderRepository.count()).isEqualTo(before + 1);
        assertThat(orderDetailRepository.countByOrderOrderId(r.orderId())).isEqualTo(2);
        assertThat(r.status()).isEqualTo("PENDING");
        // 2 x 45.000 + 1 x 42.000 = 132.000
        assertThat(r.totalAmount()).isEqualByComparingTo("132000");
        assertThat(r.items()).extracting(i -> i.lineTotal().intValue()).containsExactly(90000, 42000);
    }

    @Test
    @DisplayName("Size L + 2 topping: UnitPrice = giá món + phụ thu size + topping")
    void priceWithOptions() {
        OrderItemRequest it = new OrderItemRequest(1, 2, 2, "LESS", 50, List.of(1, 4));
        OrderResponse r = orderService.createOrder(request("DELIVERY", List.of(it)), null);
        // 45.000 + 10.000 + 8.000 + 12.000 = 75.000 / ly, x2 = 150.000
        assertThat(r.items().get(0).unitPrice()).isEqualByComparingTo("75000");
        assertThat(r.totalAmount()).isEqualByComparingTo("150000");
        assertThat(r.items().get(0).toppings()).hasSize(2);
        assertThat(r.items().get(0).iceLevel()).isEqualTo("LESS");
    }

    @Test
    @DisplayName("TC05 - Số lượng 0 hoặc âm bị từ chối, không tạo đơn")
    void rejectZeroQuantity() {
        long before = orderRepository.count();
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(item(1, 0))), null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(item(1, -3))), null))
                .isInstanceOf(BusinessException.class);
        assertThat(orderRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("TC06 - productId không tồn tại => 404, không lưu đơn")
    void rejectUnknownProduct() {
        long before = orderRepository.count();
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(item(1, 1), item(9999, 1))), null))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(orderRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("Món ngừng bán / thuộc danh mục ẩn / topping tạm hết / quá 3 topping đều bị từ chối")
    void rejectUnavailable() {
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(item(4, 1))), null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("ngừng bán");
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(item(5, 1))), null))
                .isInstanceOf(BusinessException.class);
        OrderItemRequest badTopping = new OrderItemRequest(1, 1, null, null, null, List.of(5));
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(badTopping)), null))
                .isInstanceOf(BusinessException.class);
        OrderItemRequest tooMany = new OrderItemRequest(1, 1, null, null, null, List.of(1, 2, 3, 4));
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(tooMany)), null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("tối đa");
        OrderItemRequest badSugar = new OrderItemRequest(1, 1, null, null, 45, List.of());
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of(badSugar)), null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Đơn không có món và giao tận nơi thiếu địa chỉ bị từ chối")
    void rejectEmptyAndMissingAddress() {
        assertThatThrownBy(() -> orderService.createOrder(request("DELIVERY", List.of()), null))
                .isInstanceOf(BusinessException.class);
        OrderRequest noAddress = new OrderRequest("A", "0912345678", "DELIVERY", "  ", null, List.of(item(1, 1)));
        assertThatThrownBy(() -> orderService.createOrder(noAddress, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("địa chỉ");
    }

    @Test
    @DisplayName("TC09 + luồng đầy đủ giao tận nơi: PENDING -> ... -> COMPLETED")
    void fullDeliveryFlow() {
        Long id = orderService.createOrder(request("DELIVERY", List.of(item(1, 1))), null).orderId();
        assertThat(orderService.updateStatus(id, status("CONFIRMED"), "staff").status()).isEqualTo("CONFIRMED");
        assertThat(orderRepository.findById(id).orElseThrow().getStatus().name()).isEqualTo("CONFIRMED");
        orderService.updateStatus(id, status("PREPARING"), "staff");
        orderService.updateStatus(id, status("READY"), "staff");
        // Chuyển sang DELIVERING bắt buộc chọn đơn vị giao
        assertThatThrownBy(() -> orderService.updateStatus(id, status("DELIVERING"), "staff"))
                .isInstanceOf(BusinessException.class);
        orderService.updateStatus(id, new StatusUpdateRequest("DELIVERING", null, null, 1, "T-1",
                new BigDecimal("15000")), "staff");
        OrderResponse done = orderService.updateStatus(id, status("COMPLETED"), "staff");
        assertThat(done.status()).isEqualTo("COMPLETED");
        assertThat(done.delivery().status()).isEqualTo("DELIVERED");
        assertThat(done.history()).hasSize(6);
        assertThat(done.nextStatuses()).isEmpty();
    }

    @Test
    @DisplayName("Nhận tại quầy: READY -> COMPLETED, không qua DELIVERING")
    void pickupFlow() {
        OrderResponse r = orderService.createOrder(request("PICKUP", List.of(item(2, 1))), null);
        assertThat(r.deliveryAddress()).isEqualTo(OrderService.PICKUP_ADDRESS);
        Long id = r.orderId();
        orderService.updateStatus(id, status("CONFIRMED"), "staff");
        orderService.updateStatus(id, status("PREPARING"), "staff");
        orderService.updateStatus(id, status("READY"), "staff");
        assertThatThrownBy(() -> orderService.updateStatus(id, status("DELIVERING"), "staff"))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(orderService.updateStatus(id, status("COMPLETED"), "staff").status()).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("TC10 - PENDING -> COMPLETED bị từ chối; bấm 2 lần cùng trạng thái bị từ chối")
    void rejectInvalidTransition() {
        Long id = orderService.createOrder(request("DELIVERY", List.of(item(1, 1))), null).orderId();
        assertThatThrownBy(() -> orderService.updateStatus(id, status("COMPLETED"), "staff"))
                .isInstanceOf(InvalidStatusTransitionException.class);
        orderService.updateStatus(id, status("CONFIRMED"), "staff");
        assertThatThrownBy(() -> orderService.updateStatus(id, status("CONFIRMED"), "staff"))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThatThrownBy(() -> orderService.updateStatus(id, status("KHONG_CO"), "staff"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Hủy đơn phải có lý do; đơn đã hủy không đổi trạng thái được nữa")
    void cancelRules() {
        Long id = orderService.createOrder(request("DELIVERY", List.of(item(1, 1))), null).orderId();
        assertThatThrownBy(() -> orderService.updateStatus(id, status("CANCELLED"), "staff"))
                .isInstanceOf(BusinessException.class);
        OrderResponse c = orderService.updateStatus(id,
                new StatusUpdateRequest("CANCELLED", null, "Hết nguyên liệu", null, null, null), "staff");
        assertThat(c.cancelReason()).isEqualTo("Hết nguyên liệu");
        assertThatThrownBy(() -> orderService.updateStatus(id, status("CONFIRMED"), "staff"))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    @DisplayName("Khách tra cứu: đúng SĐT xem được, sai SĐT => 404")
    void customerLookup() {
        Long id = orderService.createOrder(request("DELIVERY", List.of(item(1, 1))), null).orderId();
        assertThat(orderService.getOrderForCustomer(id, "0912345678", null).orderId()).isEqualTo(id);
        assertThatThrownBy(() -> orderService.getOrderForCustomer(id, "0999999999", null))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
