package com.bulanda.shop.cart.domain.exception;

import com.bulanda.shop.cart.domain.CartId;

public class CartAccessDeniedException extends CartException {

    public CartAccessDeniedException(CartId cartId) {
        super("CART_ACCESS_DENIED", "Access to cart %s denied".formatted(cartId.value()));
    }
}
