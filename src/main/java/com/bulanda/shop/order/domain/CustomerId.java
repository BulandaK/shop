package com.bulanda.shop.order.domain;

import java.util.Objects;

/** Klient składający zamówienie. Osobny typ niż {@code UserId} koszyka — domeny nie dzielą modelu. */
public record CustomerId(String value) {
    public CustomerId {
        Objects.requireNonNull(value, "CustomerId can't be null");
        if (value.isBlank()) throw new IllegalArgumentException("CustomerId can't be blank");
    }
}
