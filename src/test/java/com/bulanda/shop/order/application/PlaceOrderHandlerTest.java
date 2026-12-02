package com.bulanda.shop.order.application;

import com.bulanda.shop.order.application.command.PlaceOrderCommand;
import com.bulanda.shop.order.application.command.PlaceOrderHandler;
import com.bulanda.shop.order.application.port.OrderNotifier;
import com.bulanda.shop.order.application.port.OrderRepository;
import com.bulanda.shop.order.domain.*;
import com.bulanda.shop.order.domain.event.OrderProcessingStarted;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/** Test use case'u bez Springa i Redisa — porty zastąpione prostymi fake'ami w pamięci. */
class PlaceOrderHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");

    private final InMemoryOrders orders = new InMemoryOrders();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final PlaceOrderHandler handler =
            new PlaceOrderHandler(orders, notifier, Clock.fixed(NOW, ZoneOffset.UTC));

    private static PlaceOrderCommand command(UUID requestId) {
        return new PlaceOrderCommand(requestId, UUID.randomUUID(), new CustomerId("alice"),
                List.of(new OrderLine(1L, "Kubek", new Money(new BigDecimal("10.00")), 3)),
                NOW.minusSeconds(1));
    }

    @Test
    void placesOrderInProcessingAndNotifiesCustomer() {
        UUID requestId = UUID.randomUUID();

        OrderId id = handler.handle(command(requestId));

        assertThat(id.value()).isEqualTo(requestId);
        Order saved = orders.findById(id).orElseThrow();
        assertThat(saved.status()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(notifier.sent).containsExactly(new OrderProcessingStarted(
                id, new CustomerId("alice"), new Money(new BigDecimal("30.00")), NOW));
    }

    @Test
    void duplicateRequestDoesNotCreateSecondOrderNorNotification() {
        UUID requestId = UUID.randomUUID();

        handler.handle(command(requestId));
        handler.handle(command(requestId));

        assertThat(orders.findByCustomer(new CustomerId("alice"))).hasSize(1);
        assertThat(notifier.sent).hasSize(1);
    }

    static class InMemoryOrders implements OrderRepository {
        private final Map<OrderId, Order> byId = new ConcurrentHashMap<>();

        @Override
        public boolean addIfAbsent(Order order) {
            return byId.putIfAbsent(order.id(), order) == null;
        }

        @Override
        public Optional<Order> findById(OrderId id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public List<Order> findByCustomer(CustomerId customerId) {
            return byId.values().stream().filter(o -> o.customerId().equals(customerId)).toList();
        }
    }

    static class RecordingNotifier implements OrderNotifier {
        final List<OrderProcessingStarted> sent = new ArrayList<>();

        @Override
        public void processingStarted(OrderProcessingStarted event) {
            sent.add(event);
        }
    }
}
