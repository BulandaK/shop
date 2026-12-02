package com.bulanda.shop.order.domain;

import com.bulanda.shop.order.domain.event.OrderProcessingStarted;
import com.bulanda.shop.order.domain.exception.EmptyOrderException;
import com.bulanda.shop.order.domain.exception.InvalidOrderStateException;
import com.bulanda.shop.order.domain.exception.OrderAccessDeniedException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Agregat zamówienia. Czysta Java — bez Springa, Redisa i bez zależności od koszyka.
 * <p>
 * Cykl życia: {@link OrderStatus#PLACED} → {@link OrderStatus#PROCESSING}.
 * Przejście do realizacji zwraca zdarzenie {@link OrderProcessingStarted}, na podstawie którego
 * warstwa aplikacji wysyła powiadomienie do klienta.
 */
public class Order {

    private final OrderId id;
    private final CustomerId customerId;
    private final UUID sourceCartId;
    private final List<OrderLine> lines;
    private final Money total;
    private final Instant placedAt;
    private OrderStatus status;
    private Instant processingStartedAt;

    public Order(OrderId id, CustomerId customerId, UUID sourceCartId, List<OrderLine> lines,
                 OrderStatus status, Instant placedAt, Instant processingStartedAt) {
        this.id = Objects.requireNonNull(id);
        this.customerId = Objects.requireNonNull(customerId);
        this.sourceCartId = sourceCartId;
        this.lines = List.copyOf(lines);
        this.total = this.lines.stream().map(OrderLine::total).reduce(Money.ZERO, Money::add);
        this.status = Objects.requireNonNull(status);
        this.placedAt = Objects.requireNonNull(placedAt);
        this.processingStartedAt = processingStartedAt;
    }

    /** Składa nowe zamówienie. Suma jest liczona tutaj z pozycji — domena nie ufa sumie z zewnątrz. */
    public static Order place(OrderId id, CustomerId customerId, UUID sourceCartId,
                              List<OrderLine> lines, Instant now) {
        if (lines.isEmpty()) throw new EmptyOrderException(id);
        return new Order(id, customerId, sourceCartId, lines, OrderStatus.PLACED, now, null);
    }

    public OrderProcessingStarted startProcessing(Instant now) {
        if (status != OrderStatus.PLACED) {
            throw new InvalidOrderStateException(id, status, OrderStatus.PLACED);
        }
        status = OrderStatus.PROCESSING;
        processingStartedAt = now;
        return new OrderProcessingStarted(id, customerId, total, now);
    }

    /** Izolacja klientów: tylko właściciel widzi swoje zamówienie. */
    public void ensureOwnedBy(CustomerId requester) {
        if (!customerId.equals(requester)) throw new OrderAccessDeniedException(id);
    }

    public OrderId id() { return id; }
    public CustomerId customerId() { return customerId; }
    public UUID sourceCartId() { return sourceCartId; }
    public List<OrderLine> lines() { return lines; }
    public Money total() { return total; }
    public OrderStatus status() { return status; }
    public Instant placedAt() { return placedAt; }
    public Instant processingStartedAt() { return processingStartedAt; }
}
