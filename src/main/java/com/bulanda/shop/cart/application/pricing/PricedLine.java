package com.bulanda.shop.cart.application.pricing;

import java.math.BigDecimal;

/** Pozycja koszyka z ceną pobraną z serwisu produktów. {@code available=false}, gdy produktu już nie ma. */
public record PricedLine(Long productId, String name, BigDecimal unitPrice, int quantity,
                         BigDecimal lineTotal, boolean available) {

    static PricedLine available(Long productId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
        return new PricedLine(productId, name, unitPrice, quantity, lineTotal, true);
    }

    static PricedLine unavailable(Long productId, int quantity) {
        return new PricedLine(productId, null, null, quantity, null, false);
    }
}
