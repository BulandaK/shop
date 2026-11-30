package com.bulanda.shop.cart.infrastructure.event;

import com.bulanda.shop.cart.application.command.OrderRequest;
import com.bulanda.shop.cart.application.port.OrderRequestPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** Publikuje zlecenie jako zdarzenie aplikacyjne Springa — domena zamówień może je odebrać przez @EventListener. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpringOrderRequestPublisher implements OrderRequestPublisher {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(OrderRequest orderRequest) {
        log.info("Wygenerowano zlecenie {} dla koszyka {} (suma {})",
                orderRequest.id(), orderRequest.cartId(), orderRequest.total());
        eventPublisher.publishEvent(orderRequest);
    }
}
