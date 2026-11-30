package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.application.OwnedCartLoader;
import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.application.port.OrderRequestPublisher;
import com.bulanda.shop.cart.application.pricing.CartPricing;
import com.bulanda.shop.cart.application.pricing.PricedCart;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.ProductId;
import com.bulanda.shop.cart.domain.event.CartCheckedOut;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;

/**
 * Zatwierdza koszyk i generuje zlecenie.
 * 1. domena sprawdza reguły (otwarty, niewygasły, niepusty),
 * 2. repozytorium atomowo zamyka koszyk i zwraca zawartość z chwili zamknięcia,
 * 3. zawartość jest wyceniana i publikowana jako {@link OrderRequest}.
 */
@Service
@RequiredArgsConstructor
public class CheckoutHandler {

    private final OwnedCartLoader cartLoader;
    private final CartRepository cartRepository;
    private final CartPricing cartPricing;
    private final OrderRequestPublisher orderRequestPublisher;
    private final Clock clock;

    public OrderRequest handle(CheckoutCommand command) {
        Cart cart = cartLoader.load(command.cartId(), command.userId());
        CartCheckedOut event = cart.checkout(clock.instant());

        Map<ProductId, Integer> finalItems = cartRepository.checkout(event);
        PricedCart priced = cartPricing.price(finalItems);

        OrderRequest orderRequest = new OrderRequest(UUID.randomUUID(), event.cartId().value(),
                event.userId().value(), priced.lines(), priced.total(), event.at());
        orderRequestPublisher.publish(orderRequest);
        return orderRequest;
    }
}
