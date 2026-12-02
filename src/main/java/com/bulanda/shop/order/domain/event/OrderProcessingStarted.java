package com.bulanda.shop.order.domain.event;

import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.Money;
import com.bulanda.shop.order.domain.OrderId;

import java.time.Instant;

/** Zdarzenie domenowe: rozpoczęto realizację zamówienia. Na jego podstawie wysyłane jest powiadomienie. */
public record OrderProcessingStarted(OrderId orderId, CustomerId customerId, Money total, Instant at) {
}
