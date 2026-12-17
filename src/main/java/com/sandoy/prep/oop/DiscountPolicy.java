package com.sandoy.prep.oop;

import java.math.BigDecimal;

public interface DiscountPolicy {
    BigDecimal apply(BigDecimal amount);
}
