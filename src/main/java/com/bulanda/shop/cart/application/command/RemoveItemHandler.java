package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.application.OwnedCartLoader;
import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.event.ItemRemoved;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@RequiredArgsConstructor
public class RemoveItemHandler {

    private final OwnedCartLoader cartLoader;
    private final CartRepository cartRepository;
    private final Clock clock;

    public void handle(RemoveItemCommand command) {
        Cart cart = cartLoader.load(command.cartId(), command.userId());
        ItemRemoved event = cart.removeItem(command.productId(), command.quantity(), clock.instant());
        cartRepository.removeItem(event);
    }
}
