package com.bulanda.shop.cart.application;

import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.UserId;
import com.bulanda.shop.cart.domain.exception.CartNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Wczytuje koszyk i sprawdza, czy należy do użytkownika wykonującego operację.
 * Używane przez wszystkie komendy i zapytania na istniejącym koszyku (izolacja użytkowników, DRY).
 */
@Component
@RequiredArgsConstructor
public class OwnedCartLoader {

    private final CartRepository cartRepository;

    public Cart load(CartId cartId, UserId requester) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new CartNotFoundException(cartId));
        cart.ensureOwnedBy(requester);
        return cart;
    }
}
