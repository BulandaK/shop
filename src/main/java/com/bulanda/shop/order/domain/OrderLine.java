package com.bulanda.shop.order.domain;

import java.util.Objects;

/** Pozycja zamówienia z ceną zamrożoną w chwili złożenia. */
public record OrderLine(long productId, String name, Money unitPrice, int quantity) {
    public OrderLine {
        Objects.requireNonNull(unitPrice, "Unit price can't be null");
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be > 0");
    }

    public Money total() { return unitPrice.times(quantity); }
}
