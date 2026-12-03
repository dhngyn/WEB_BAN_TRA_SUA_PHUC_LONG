package com.phuclong.dto;

import com.phuclong.entity.Size;
import java.math.BigDecimal;

/** Size ly và phụ thu. */
public record SizeResponse(Integer sizeId, String sizeName, BigDecimal extraPrice) {

    public static SizeResponse from(Size s) {
        return new SizeResponse(s.getSizeId(), s.getSizeName(), s.getExtraPrice());
    }
}
