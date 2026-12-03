package com.phuclong.service;

import com.phuclong.dto.DailyReportResponse;
import com.phuclong.dto.RevenuePointResponse;
import com.phuclong.dto.TopProductResponse;
import com.phuclong.entity.Order;
import com.phuclong.entity.OrderStatus;
import com.phuclong.exception.BusinessException;
import com.phuclong.repository.OrderDetailRepository;
import com.phuclong.repository.OrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Báo cáo doanh thu (Người 5 - mục 10.3).
 * Quy tắc đã chốt:
 * - Doanh thu = tổng TotalAmount của đơn COMPLETED (không tính CANCELLED và đơn đang xử lý).
 * - Ngày kinh doanh tính theo OrderDate (múi giờ app.time-zone, mặc định Asia/Ho_Chi_Minh),
 *   từ 00:00 đến trước 00:00 ngày hôm sau.
 */
@Service
public class ReportService {

    /** Số ngày tối đa cho báo cáo theo khoảng. */
    public static final int MAX_RANGE_DAYS = 62;
    private static final int TOP_PRODUCT_LIMIT = 5;

    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;

    public ReportService(OrderRepository orderRepository, OrderDetailRepository orderDetailRepository) {
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
    }

    /** Báo cáo 1 ngày (GET /api/staff/reports/daily?date=yyyy-MM-dd). */
    @Transactional(readOnly = true)
    public DailyReportResponse dailyReport(LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to = date.plusDays(1).atStartOfDay();
        List<Order> orders = orderRepository.findByOrderDateGreaterThanEqualAndOrderDateLessThan(from, to);

        Map<OrderStatus, Long> byStatus = OrderService.countByStatus(orders);
        long completed = byStatus.get(OrderStatus.COMPLETED);
        long cancelled = byStatus.get(OrderStatus.CANCELLED);
        long inProgress = orders.size() - completed - cancelled;
        BigDecimal revenue = sumRevenue(orders);
        BigDecimal avg = completed == 0 ? BigDecimal.ZERO
                : revenue.divide(BigDecimal.valueOf(completed), 0, RoundingMode.HALF_UP);

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        byStatus.forEach((k, v) -> statusCounts.put(k.name(), v));

        List<TopProductResponse> top = orderDetailRepository.topProducts(OrderStatus.COMPLETED, from, to).stream()
                .limit(TOP_PRODUCT_LIMIT)
                .map(r -> new TopProductResponse(
                        ((Number) r[0]).intValue(),
                        (String) r[1],
                        ((Number) r[2]).longValue(),
                        toBigDecimal(r[3])))
                .toList();

        return new DailyReportResponse(date, orders.size(), completed, cancelled, inProgress,
                revenue, avg, statusCounts, top);
    }

    /** Doanh thu theo từng ngày trong khoảng [from, to] (GET /api/staff/reports/range). */
    @Transactional(readOnly = true)
    public List<RevenuePointResponse> revenueByDay(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BusinessException("Vui lòng chọn ngày bắt đầu và ngày kết thúc.");
        }
        if (to.isBefore(from)) {
            throw new BusinessException("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw new BusinessException("Khoảng thời gian tối đa " + MAX_RANGE_DAYS + " ngày.");
        }
        List<Order> orders = orderRepository.findByOrderDateGreaterThanEqualAndOrderDateLessThan(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Map<LocalDate, List<Order>> byDate = orders.stream()
                .collect(Collectors.groupingBy(o -> o.getOrderDate().toLocalDate()));

        List<RevenuePointResponse> points = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            List<Order> list = byDate.getOrDefault(d, List.of());
            Map<OrderStatus, Long> counts = OrderService.countByStatus(list);
            points.add(new RevenuePointResponse(d, list.size(), counts.get(OrderStatus.COMPLETED),
                    counts.get(OrderStatus.CANCELLED), sumRevenue(list)));
        }
        return points;
    }

    /** Chỉ cộng đơn COMPLETED. */
    private static BigDecimal sumRevenue(List<Order> orders) {
        return orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        return new BigDecimal(value.toString());
    }
}
