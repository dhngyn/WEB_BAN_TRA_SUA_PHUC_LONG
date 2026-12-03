package com.phuclong.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Báo cáo cuối ngày (mục 10.3).
 * Quy tắc: doanh thu chỉ tính đơn COMPLETED; đơn CANCELLED không tính.
 *
 * @param totalOrders       tổng số đơn tạo trong ngày (mọi trạng thái)
 * @param completedOrders   số đơn hoàn tất
 * @param cancelledOrders   số đơn hủy
 * @param inProgressOrders  số đơn đang xử lý (chưa hoàn tất, chưa hủy)
 * @param revenue           tổng TotalAmount của đơn COMPLETED
 * @param averageOrderValue revenue / completedOrders
 * @param statusCounts      số đơn theo từng trạng thái
 * @param topProducts       sản phẩm bán chạy (theo đơn COMPLETED)
 */
public record DailyReportResponse(LocalDate date, long totalOrders, long completedOrders, long cancelledOrders,
                                  long inProgressOrders, BigDecimal revenue, BigDecimal averageOrderValue,
                                  Map<String, Long> statusCounts, List<TopProductResponse> topProducts) {
}
