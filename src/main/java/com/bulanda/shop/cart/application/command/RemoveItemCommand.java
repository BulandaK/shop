package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.ProductId;
import com.bulanda.shop.cart.domain.UserId;

public record RemoveItemCommand(UserId userId, CartId cartId, ProductId productId, int quantity) {
}
