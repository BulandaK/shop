package com.bulanda.shop.order.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Własny typ pieniędzy domeny zamówień (celowo nie współdzielony z koszykiem). */
public record Money(BigDecimal amount) {
    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        Objects.requireNonNull(amount, "Amount can't be null");
        if (amount.signum() < 0) throw new IllegalArgumentException("Amount can't be negative");
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public Money add(Money other) { return new Money(amount.add(other.amount)); }
    public Money times(int quantity) { return new Money(amount.multiply(BigDecimal.valueOf(quantity))); }
}
