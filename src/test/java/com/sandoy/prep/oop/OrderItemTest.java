package com.sandoy.prep.oop;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderItemTest {

    @Test
    void recordProvidesConsistentEqualsAndHashCodeForHashMapKey() {
        OrderItem first = new OrderItem("SKU-01", new BigDecimal("10000"), 2);
        OrderItem second = new OrderItem("SKU-01", new BigDecimal("10000"), 2);

        Map<OrderItem, String> reservations = new HashMap<>();
        reservations.put(first, "RESERVED");

        assertEquals("RESERVED", reservations.get(second));
    }

    @Test
    void strategyPatternAppliesPercentageDiscount() {
        OrderItem item = new OrderItem("SKU-01", new BigDecimal("100000"), 1);
        DiscountPolicy policy = new PercentageDiscountPolicy(new BigDecimal("0.10"));

        BigDecimal finalPrice = policy.apply(item.subtotal());

        assertEquals(0, new BigDecimal("90000.00").compareTo(finalPrice));
    }
}
