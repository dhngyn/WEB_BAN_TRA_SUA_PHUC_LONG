package com.phuclong.dto;

import java.time.LocalDateTime;

/** Một lần đổi trạng thái đơn. */
public record StatusHistoryResponse(String fromStatus, String fromLabel, String toStatus, String toLabel,
                                    String changedBy, LocalDateTime changedAt, String note) {
}
