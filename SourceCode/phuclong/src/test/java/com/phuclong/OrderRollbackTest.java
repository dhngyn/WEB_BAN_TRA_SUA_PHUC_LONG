package com.phuclong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.phuclong.dto.OrderItemRequest;
import com.phuclong.dto.OrderRequest;
import com.phuclong.entity.OrderStatusHistory;
import com.phuclong.repository.OrderDetailRepository;
import com.phuclong.repository.OrderRepository;
import com.phuclong.repository.OrderStatusHistoryRepository;
import com.phuclong.service.OrderService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * TC11 - Lỗi xảy ra SAU KHI đã insert Orders + OrderDetails (giả lập lỗi khi ghi lịch sử)
 * => transaction phải rollback, không còn đơn thiếu chi tiết / đơn dở dang.
 */
@SpringBootTest
class OrderRollbackTest {

    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderDetailRepository orderDetailRepository;

    @MockitoBean
    private OrderStatusHistoryRepository historyRepository;

    @Test
    @DisplayName("TC11 - Lỗi giữa chừng khi tạo đơn => rollback toàn bộ")
    void rollbackWhenSavingFails() {
        when(historyRepository.save(any(OrderStatusHistory.class)))
                .thenThrow(new IllegalStateException("Giả lập lỗi database"));
        long orders = orderRepository.count();
        long details = orderDetailRepository.count();

        OrderRequest req = new OrderRequest("Test Rollback", "0912345678", "DELIVERY", "HCM", null,
                List.of(new OrderItemRequest(1, 2, null, null, null, List.of(1)),
                        new OrderItemRequest(3, 1, null, null, null, List.of())));
        assertThatThrownBy(() -> orderService.createOrder(req, null)).isInstanceOf(IllegalStateException.class);

        assertThat(orderRepository.count()).isEqualTo(orders);
        assertThat(orderDetailRepository.count()).isEqualTo(details);
    }
}
