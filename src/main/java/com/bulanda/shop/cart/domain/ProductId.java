package com.bulanda.shop.cart.domain;

import java.util.Objects;

public record ProductId(Long value) {

    public ProductId {
        Objects.requireNonNull(value, "ProductId can't be null");
        if (value <= 0) throw new IllegalArgumentException("ProductId must be > 0");
    }
}
