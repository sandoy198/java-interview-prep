package com.sandoy.prep.oop;

import java.math.BigDecimal;
import java.util.Objects;

public final class PercentageDiscountPolicy implements DiscountPolicy {
    private final BigDecimal rate;

    public PercentageDiscountPolicy(BigDecimal rate) {
        Objects.requireNonNull(rate, "rate must not be null");
        if (rate.compareTo(BigDecimal.ZERO) < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("rate must be between 0 and 1");
        }
        this.rate = rate;
    }

    @Override
    public BigDecimal apply(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount must not be null");
        return amount.subtract(amount.multiply(rate));
    }
}
