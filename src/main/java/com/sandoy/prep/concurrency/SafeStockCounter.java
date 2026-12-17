package com.sandoy.prep.concurrency;

import java.util.concurrent.atomic.AtomicInteger;

public final class SafeStockCounter {
    private final AtomicInteger stock;

    public SafeStockCounter(int initialStock) {
        if (initialStock < 0) {
            throw new IllegalArgumentException("initialStock must not be negative");
        }
        this.stock = new AtomicInteger(initialStock);
    }

    public boolean tryReserve() {
        while (true) {
            int current = stock.get();
            if (current <= 0) {
                return false;
            }
            if (stock.compareAndSet(current, current - 1)) {
                return true;
            }
        }
    }

    public int remainingStock() {
        return stock.get();
    }
}
