package com.phuclong.controller;

import com.phuclong.dto.DailyReportResponse;
import com.phuclong.dto.RevenuePointResponse;
import com.phuclong.service.ReportService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** API báo cáo (Người 5). Chỉ quản lý (MANAGER). */
@RestController
@RequestMapping("/api/staff/reports")
public class ReportController {

    private final ReportService reportService;
    private final Clock clock;

    public ReportController(ReportService reportService, Clock clock) {
        this.reportService = reportService;
        this.clock = clock;
    }

    /** GET /api/staff/reports/daily?date=2026-11-18 (bỏ trống = hôm nay). */
    @GetMapping("/daily")
    public DailyReportResponse daily(@RequestParam(required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reportService.dailyReport(date == null ? LocalDate.now(clock) : date);
    }

    /** GET /api/staff/reports/range?from=2026-11-12&to=2026-11-18 (bỏ trống = 7 ngày gần nhất). */
    @GetMapping("/range")
    public List<RevenuePointResponse> range(@RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate end = to == null ? LocalDate.now(clock) : to;
        LocalDate start = from == null ? end.minusDays(6) : from;
        return reportService.revenueByDay(start, end);
    }
}
