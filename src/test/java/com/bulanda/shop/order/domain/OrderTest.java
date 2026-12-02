package com.bulanda.shop.order.domain;

import com.bulanda.shop.order.domain.event.OrderProcessingStarted;
import com.bulanda.shop.order.domain.exception.EmptyOrderException;
import com.bulanda.shop.order.domain.exception.InvalidOrderStateException;
import com.bulanda.shop.order.domain.exception.OrderAccessDeniedException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderTest {

    private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");
    private static final CustomerId ALICE = new CustomerId("alice");
    private static final OrderId ID = new OrderId(UUID.randomUUID());

    private static Order placedOrder() {
        return Order.place(ID, ALICE, UUID.randomUUID(), List.of(
                new OrderLine(1L, "Kubek", new Money(new BigDecimal("19.99")), 2),
                new OrderLine(2L, "Talerz", new Money(new BigDecimal("5.00")), 1)), NOW);
    }

    @Test
    void placedOrderComputesTotalFromLines() {
        Order order = placedOrder();

        assertThat(order.status()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.total()).isEqualTo(new Money(new BigDecimal("44.98")));
    }

    @Test
    void cannotPlaceEmptyOrder() {
        assertThatThrownBy(() -> Order.place(ID, ALICE, UUID.randomUUID(), List.of(), NOW))
                .isInstanceOf(EmptyOrderException.class);
    }

    @Test
    void startingProcessingChangesStatusAndEmitsEvent() {
        Order order = placedOrder();
        Instant later = NOW.plusSeconds(5);

        OrderProcessingStarted event = order.startProcessing(later);

        assertThat(order.status()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(order.processingStartedAt()).isEqualTo(later);
        assertThat(event).isEqualTo(new OrderProcessingStarted(ID, ALICE, order.total(), later));
    }

    @Test
    void processingCannotStartTwice() {
        Order order = placedOrder();
        order.startProcessing(NOW);

        assertThatThrownBy(() -> order.startProcessing(NOW))
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    void onlyOwnerCanAccessOrder() {
        Order order = placedOrder();

        order.ensureOwnedBy(ALICE);
        assertThatThrownBy(() -> order.ensureOwnedBy(new CustomerId("bob")))
                .isInstanceOf(OrderAccessDeniedException.class);
    }
}
