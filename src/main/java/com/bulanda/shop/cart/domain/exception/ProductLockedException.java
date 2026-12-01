package com.bulanda.shop.cart.domain.exception;

import com.bulanda.shop.cart.domain.ProductId;

/** Wszystkie dostępne sztuki produktu są zablokowane w koszykach (także w innych koszykach). */
public class ProductLockedException extends CartException {
    public ProductLockedException(ProductId productId) {
        super("PRODUCT_LOCKED",
                "Brak wolnych sztuk produktu %s — pozostałe są zarezerwowane w koszykach".formatted(productId.value()));
    }
}
