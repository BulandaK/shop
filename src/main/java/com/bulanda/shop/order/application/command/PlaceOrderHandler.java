package com.bulanda.shop.order.application.command;

import com.bulanda.shop.order.application.port.OrderNotifier;
import com.bulanda.shop.order.application.port.OrderRepository;
import com.bulanda.shop.order.domain.Order;
import com.bulanda.shop.order.domain.OrderId;
import com.bulanda.shop.order.domain.event.OrderProcessingStarted;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Use case: przyjęcie zlecenia i rozpoczęcie realizacji zamówienia.
 * <ol>
 *   <li>domena tworzy zamówienie i przechodzi do realizacji (zwraca zdarzenie),</li>
 *   <li>repozytorium zapisuje je atomowo tylko, jeśli to nowe zlecenie,</li>
 *   <li>klient dostaje powiadomienie o rozpoczęciu realizacji.</li>
 * </ol>
 * Idempotencja: id zamówienia = id zlecenia z koszyka. Gdy to samo zlecenie przyjdzie dwa razy
 * (ponowienie, dostarczenie "co najmniej raz" przez kolejkę), drugi raz nic się nie zapisze
 * i klient nie dostanie zdublowanego powiadomienia.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlaceOrderHandler {

    private final OrderRepository orderRepository;
    private final OrderNotifier orderNotifier;
    private final Clock clock;

    public OrderId handle(PlaceOrderCommand command) {
        OrderId orderId = new OrderId(command.requestId());
        Order order = Order.place(orderId, command.customerId(), command.cartId(),
                command.lines(), command.requestedAt());
        OrderProcessingStarted started = order.startProcessing(clock.instant());

        if (!orderRepository.addIfAbsent(order)) {
            log.info("Zlecenie {} już przyjęte — pomijam duplikat", orderId.value());
            return orderId;
        }
        orderNotifier.processingStarted(started);
        return orderId;
    }
}
