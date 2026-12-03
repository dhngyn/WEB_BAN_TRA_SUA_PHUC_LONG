package com.phuclong;

import static org.assertj.core.api.Assertions.assertThat;

import com.phuclong.dto.DailyReportResponse;
import com.phuclong.dto.OrderItemRequest;
import com.phuclong.dto.OrderRequest;
import com.phuclong.dto.StatusUpdateRequest;
import com.phuclong.service.OrderService;
import com.phuclong.service.ReportService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Báo cáo ngày (Người 5): doanh thu chỉ tính đơn COMPLETED, không tính CANCELLED. */
@SpringBootTest
@Transactional
class ReportServiceTest {

    @Autowired
    private OrderService orderService;
    @Autowired
    private ReportService reportService;
    @Autowired
    private Clock clock;

    private Long newOrder(int productId, int qty, String method) {
        OrderRequest r = new OrderRequest("Khách", "0912345678", method, "HCM", null,
                List.of(new OrderItemRequest(productId, qty, null, null, null, List.of())));
        return orderService.createOrder(r, null).orderId();
    }

    private void move(Long id, String... statuses) {
        for (String s : statuses) {
            orderService.updateStatus(id, new StatusUpdateRequest(s, null, "Lý do test", 1, null, null), "staff");
        }
    }

    @Test
    @DisplayName("Doanh thu = tổng đơn hoàn tất; đơn hủy và đơn đang xử lý không tính")
    void revenueOnlyCompleted() {
        Long a = newOrder(1, 2, "PICKUP");      // 90.000 - hoàn tất
        Long b = newOrder(3, 1, "DELIVERY");    // 42.000 - hoàn tất
        Long c = newOrder(2, 1, "DELIVERY");    // 52.000 - hủy
        newOrder(1, 1, "DELIVERY");             // 45.000 - còn chờ
        move(a, "CONFIRMED", "PREPARING", "READY", "COMPLETED");
        move(b, "CONFIRMED", "PREPARING", "READY", "DELIVERING", "COMPLETED");
        move(c, "CANCELLED");

        DailyReportResponse r = reportService.dailyReport(LocalDate.now(clock));
        assertThat(r.totalOrders()).isEqualTo(4);
        assertThat(r.completedOrders()).isEqualTo(2);
        assertThat(r.cancelledOrders()).isEqualTo(1);
        assertThat(r.inProgressOrders()).isEqualTo(1);
        assertThat(r.revenue()).isEqualByComparingTo("132000");
        assertThat(r.averageOrderValue()).isEqualByComparingTo("66000");
        assertThat(r.topProducts().get(0).productName()).isEqualTo("Trà sữa truyền thống");
        assertThat(reportService.revenueByDay(LocalDate.now(clock).minusDays(6), LocalDate.now(clock))).hasSize(7);
    }
}
