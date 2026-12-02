package com.bulanda.shop.cart.infrastructure.event;

import com.bulanda.shop.cart.application.command.OrderRequest;
import com.bulanda.shop.cart.application.port.OrderRequestPublisher;
import com.bulanda.shop.cart.application.pricing.PricedLine;
import com.bulanda.shop.contracts.OrderRequested;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Tłumaczy wewnętrzne {@link OrderRequest} koszyka na kontrakt {@link OrderRequested}
 * i publikuje go jako zdarzenie aplikacyjne Springa.
 * <p>
 * Koszyk nie wie, kto odbiera zdarzenie — odbiorcą jest domena zamówień, ale tutaj nie ma do niej
 * żadnej referencji. Do zamówienia trafiają tylko pozycje dostępne w chwili zatwierdzenia.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpringOrderRequestPublisher implements OrderRequestPublisher {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(OrderRequest orderRequest) {
        log.info("Wygenerowano zlecenie {} dla koszyka {} (suma {})",
                orderRequest.id(), orderRequest.cartId(), orderRequest.total());
        eventPublisher.publishEvent(toContract(orderRequest));
    }

    private static OrderRequested toContract(OrderRequest request) {
        return new OrderRequested(request.id(), request.cartId(), request.userId(),
                request.lines().stream()
                        .filter(PricedLine::available)
                        .map(l -> new OrderRequested.Line(l.productId(), l.name(), l.unitPrice(), l.quantity()))
                        .toList(),
                request.total(), request.createdAt());
    }
}
