package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.application.OwnedCartLoader;
import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.application.port.ProductCatalog;
import com.bulanda.shop.cart.application.port.ProductInfo;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.event.ItemAdded;
import com.bulanda.shop.cart.domain.exception.ProductNotAvailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Dodaje produkt do koszyka i blokuje go dla tego koszyka.
 * Stan magazynowy pochodzi z serwisu produktów (HTTP), a sprawdzenie "czy są wolne sztuki"
 * i zapis wykonuje repozytorium atomowo — dwa koszyki nie zarezerwują tej samej sztuki.
 */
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

        ProductInfo product = productCatalog.find(command.productId())
                .orElseThrow(() -> new ProductNotAvailableException(command.productId()));
        cartRepository.addItem(event, product.availableCount());
    }
}
