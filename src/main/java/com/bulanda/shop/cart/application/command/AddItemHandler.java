package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.application.OwnedCartLoader;
import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.application.port.ProductCatalog;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.event.ItemAdded;
import com.bulanda.shop.cart.domain.exception.ProductNotAvailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@RequiredArgsConstructor
public class AddItemHandler {

    private final OwnedCartLoader cartLoader;
    private final CartRepository cartRepository;
    private final ProductCatalog productCatalog;
    private final Clock clock;

    public void handle(AddItemCommand command) {
        Cart cart = cartLoader.load(command.cartId(), command.userId());
        ItemAdded event = cart.addItem(command.productId(), command.quantity(), clock.instant());

        if (productCatalog.find(command.productId()).isEmpty()) {
            throw new ProductNotAvailableException(command.productId());
        }
        cartRepository.addItem(event);
    }
}
