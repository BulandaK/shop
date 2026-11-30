package com.bulanda.shop.cart.application.query;

import com.bulanda.shop.cart.application.OwnedCartLoader;
import com.bulanda.shop.cart.application.pricing.CartPricing;
import com.bulanda.shop.cart.application.pricing.PricedCart;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.CartStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;

/** Zapytanie: zawartość koszyka i jego łączna wartość. Niczego nie modyfikuje. */
@Service
@RequiredArgsConstructor
public class GetCartHandler {

    private final OwnedCartLoader cartLoader;
    private final CartPricing cartPricing;
    private final Clock clock;

    public CartView handle(GetCartQuery query) {
        Cart cart = cartLoader.load(query.cartId(), query.userId());
        PricedCart priced = cartPricing.price(cart.items());
        return new CartView(cart.id().value(), statusOf(cart), cart.expiresAt(), priced.lines(), priced.total());
    }

    private String statusOf(Cart cart) {
        boolean expired = cart.status() == CartStatus.OPEN && cart.isExpired(clock.instant());
        return expired ? "EXPIRED" : cart.status().name();
    }
}
