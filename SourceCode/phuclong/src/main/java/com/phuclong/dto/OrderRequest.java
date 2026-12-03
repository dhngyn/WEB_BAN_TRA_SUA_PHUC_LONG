package com.phuclong.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Yêu cầu tạo đơn từ trang checkout (POST /api/orders).
 * Không chứa totalAmount/unitPrice - backend tự tính.
 *
 * @param customerName    tên người nhận
 * @param phone           số điện thoại (10-11 số, bắt đầu bằng 0)
 * @param deliveryMethod  DELIVERY (giao tận nơi, mặc định) hoặc PICKUP (nhận tại quầy)
 * @param deliveryAddress địa chỉ giao (bắt buộc khi DELIVERY)
 * @param note            ghi chú (ví dụ "Ít đá, ít đường")
 * @param items           danh sách món (ít nhất 1)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderRequest(
        @NotBlank(message = "Vui lòng nhập họ tên.")
        @Size(max = 120, message = "Họ tên tối đa 120 ký tự.")
        String customerName,

        @NotBlank(message = "Vui lòng nhập số điện thoại.")
        @Pattern(regexp = "^0\\d{9,10}$", message = "Số điện thoại phải gồm 10-11 chữ số và bắt đầu bằng 0.")
        String phone,

        String deliveryMethod,

        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự.")
        String deliveryAddress,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
        String note,

        @NotEmpty(message = "Giỏ hàng đang trống, vui lòng chọn ít nhất 1 món.")
        List<@Valid OrderItemRequest> items) {
}
