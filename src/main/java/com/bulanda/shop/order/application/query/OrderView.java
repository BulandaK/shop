package com.bulanda.shop.order.application.query;

import com.bulanda.shop.order.domain.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderView(UUID id, UUID cartId, String status, List<Line> lines, BigDecimal total,
                        Instant placedAt, Instant processingStartedAt) {

    public record Line(long productId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }

    static OrderView of(Order order) {
        return new OrderView(order.id().value(), order.sourceCartId(), order.status().name(),
                order.lines().stream()
                        .map(l -> new Line(l.productId(), l.name(), l.unitPrice().amount(), l.quantity(),
                                l.total().amount()))
                        .toList(),
                order.total().amount(), order.placedAt(), order.processingStartedAt());
    }
}
