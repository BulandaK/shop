package com.bulanda.shop.cart.application.port;

import com.bulanda.shop.cart.domain.Money;
import com.bulanda.shop.cart.domain.ProductId;

/** @param availableCount stan magazynowy z serwisu produktów — górny limit blokad produktu */
public record ProductInfo(ProductId id, String name, Money price, long availableCount) {
}
