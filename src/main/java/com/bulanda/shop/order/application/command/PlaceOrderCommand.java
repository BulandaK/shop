package com.bulanda.shop.order.application.command;

import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.OrderLine;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** @param requestId id zlecenia od koszyka — staje się id zamówienia, co daje idempotencję */
public record PlaceOrderCommand(UUID requestId, UUID cartId, CustomerId customerId,
                                List<OrderLine> lines, Instant requestedAt) {
}
