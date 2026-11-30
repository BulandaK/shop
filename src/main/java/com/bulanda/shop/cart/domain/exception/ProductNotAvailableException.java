package com.bulanda.shop.cart.domain.exception;

import com.bulanda.shop.cart.domain.ProductId;

public class ProductNotAvailableException extends CartException {
    public ProductNotAvailableException(ProductId productId) {
        super("PRODUCT_NOT_AVAILABLE", "Produkt %s nie istnieje".formatted(productId.value()));
    }
}
