package com.sandoy.prep.oop;

import java.math.BigDecimal;
import java.util.Objects;

public record OrderItem(String sku, BigDecimal unitPrice, int quantity) {
    public OrderItem {
        Objects.requireNonNull(sku, "sku must not be null");
        Objects.requireNonNull(unitPrice, "unitPrice must not be null");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
    }

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
