package com.phuclong.dto;

import java.math.BigDecimal;

/** Sản phẩm bán chạy trong báo cáo. */
public record TopProductResponse(Integer productId, String productName, long quantity, BigDecimal revenue) {
}
