package com.phuclong.dto;

import com.phuclong.entity.Topping;
import java.math.BigDecimal;

/** Topping đang bán. */
public record ToppingResponse(Integer toppingId, String toppingName, BigDecimal price) {

    public static ToppingResponse from(Topping t) {
        return new ToppingResponse(t.getToppingId(), t.getToppingName(), t.getPrice());
    }
}
