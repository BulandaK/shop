package com.bulanda.shop.order.domain.exception;

import com.bulanda.shop.order.domain.OrderId;

public class OrderNotFoundException extends OrderException {
    public OrderNotFoundException(OrderId orderId) {
        super("ORDER_NOT_FOUND", "Order %s not found".formatted(orderId.value()));
    }
}
