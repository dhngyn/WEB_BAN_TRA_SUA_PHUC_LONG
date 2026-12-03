package com.phuclong.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Một món trong yêu cầu đặt hàng. CHỈ gồm mã món + số lượng + tùy chọn.
 * Không có unitPrice/lineTotal: nếu client cố gửi lên sẽ bị bỏ qua (ignoreUnknown),
 * backend tự lấy giá từ database.
 *
 * @param productId  mã sản phẩm (bắt buộc)
 * @param quantity   số lượng (>= 1)
 * @param sizeId     mã size (null = size mặc định)
 * @param iceLevel   NONE / LESS / NORMAL / MORE (null = NORMAL)
 * @param sugarLevel 0 / 30 / 50 / 70 / 100 (null = 70)
 * @param toppingIds danh sách mã topping (có thể rỗng)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderItemRequest(
        @NotNull(message = "Thiếu mã sản phẩm.") Integer productId,
        @NotNull(message = "Thiếu số lượng.") @Min(value = 1, message = "Số lượng phải lớn hơn 0.") Integer quantity,
        Integer sizeId,
        String iceLevel,
        Integer sugarLevel,
        List<Integer> toppingIds) {
}
