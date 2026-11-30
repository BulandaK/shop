package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.UserId;

public record CheckoutCommand(UserId userId, CartId cartId) {
}
