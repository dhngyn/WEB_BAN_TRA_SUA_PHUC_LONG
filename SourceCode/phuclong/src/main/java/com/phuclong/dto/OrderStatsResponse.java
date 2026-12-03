package com.phuclong.dto;

import java.time.LocalDate;
import java.util.Map;

/**
 * Số liệu nhanh cho dashboard nhân viên.
 *
 * @param todayCounts   số đơn hôm nay theo trạng thái
 * @param todayTotal    tổng đơn hôm nay
 * @param pendingAll    tổng đơn đang chờ xác nhận (mọi ngày)
 * @param activeAll     tổng đơn đang xử lý (CONFIRMED/PREPARING/READY/DELIVERING, mọi ngày)
 */
public record OrderStatsResponse(LocalDate date, Map<String, Long> todayCounts, long todayTotal,
                                 long pendingAll, long activeAll) {
}
