package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.event.CartCreated;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/** Tworzy koszyk. Jeśli użytkownik ma już otwarty, niewygasły koszyk — zwraca jego ID (idempotentnie). */
@Service
@RequiredArgsConstructor
public class CreateCartHandler {

    private final CartRepository cartRepository;
    private final Clock clock;

    public CartId handle(CreateCartCommand command) {
        Instant now = clock.instant();
        return cartRepository.findOpenCartOf(command.userId())
                .flatMap(cartRepository::findById)
                .filter(cart -> cart.isOpen(now))
                .map(Cart::id)
                .orElseGet(() -> {
                    CartCreated created = Cart.create(command.userId(), now);
                    cartRepository.create(created);
                    return created.cartId();
                });
    }
}
