package com.phuclong.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Size;

/** Khách tự hủy đơn khi đơn còn "Chờ xác nhận". */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CancelOrderRequest(
        String phone,
        @Size(max = 500, message = "Lý do tối đa 500 ký tự.") String reason) {
}
