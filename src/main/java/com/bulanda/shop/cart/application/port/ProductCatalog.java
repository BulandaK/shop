package com.bulanda.shop.cart.application.port;

import com.bulanda.shop.cart.domain.ProductId;

import java.util.Optional;

/** Port do serwisu produktów (implementacja komunikuje się przez HTTP). */
public interface ProductCatalog {
    Optional<ProductInfo> find(ProductId id);
}
