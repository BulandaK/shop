package com.bulanda.shop.cart.application.port;

import com.bulanda.shop.cart.domain.Money;
import com.bulanda.shop.cart.domain.ProductId;

public record ProductInfo(ProductId id, String name, Money price) {
}
