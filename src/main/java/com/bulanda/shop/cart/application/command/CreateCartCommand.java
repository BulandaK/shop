package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.domain.UserId;

public record CreateCartCommand(UserId userId) {
}
