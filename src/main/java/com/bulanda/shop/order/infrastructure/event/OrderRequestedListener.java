package com.bulanda.shop.order.infrastructure.event;

import com.bulanda.shop.contracts.OrderRequested;
import com.bulanda.shop.order.application.command.PlaceOrderCommand;
import com.bulanda.shop.order.application.command.PlaceOrderHandler;
import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.Money;
import com.bulanda.shop.order.domain.OrderLine;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Wejście do domeny zamówień: odbiera kontrakt {@link OrderRequested} (opublikowany przez koszyk)
 * i tłumaczy go na komendę własnego use case'u. To jedyne miejsce, które zna kontrakt —
 * po zamianie na RabbitMQ zmieni się tylko ten adapter ({@code @RabbitListener} zamiast {@code @EventListener}).
 */
@Component
@RequiredArgsConstructor
public class OrderRequestedListener {

    private final PlaceOrderHandler placeOrderHandler;

    @EventListener
    public void on(OrderRequested event) {
        placeOrderHandler.handle(new PlaceOrderCommand(event.requestId(), event.cartId(),
                new CustomerId(event.userId()),
                event.lines().stream()
                        .map(l -> new OrderLine(l.productId(), l.name(), new Money(l.unitPrice()), l.quantity()))
                        .toList(),
                event.requestedAt()));
    }
}
