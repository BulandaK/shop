package com.bulanda.shop.cart.application.query;

import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.UserId;

public record GetCartQuery(UserId userId, CartId cartId) {
}
