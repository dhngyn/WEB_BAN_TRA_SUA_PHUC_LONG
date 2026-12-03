package com.phuclong.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Yêu cầu đổi trạng thái (PATCH /api/staff/orders/{id}/status).
 *
 * @param status       trạng thái mới (bắt buộc)
 * @param note         ghi chú cho lịch sử (tùy chọn)
 * @param cancelReason lý do hủy (bắt buộc khi status = CANCELLED)
 * @param partnerId    đối tác giao (bắt buộc khi status = DELIVERING)
 * @param trackingCode mã vận đơn (tùy chọn)
 * @param shippingFee  phí giao (tùy chọn, >= 0)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StatusUpdateRequest(
        @NotBlank(message = "Thiếu trạng thái mới.") String status,
        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.") String note,
        @Size(max = 500, message = "Lý do hủy tối đa 500 ký tự.") String cancelReason,
        Integer partnerId,
        @Size(max = 50, message = "Mã vận đơn tối đa 50 ký tự.") String trackingCode,
        @DecimalMin(value = "0", message = "Phí giao không được âm.") BigDecimal shippingFee) {
}
