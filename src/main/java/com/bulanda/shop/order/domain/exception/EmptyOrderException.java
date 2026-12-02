package com.bulanda.shop.order.domain.exception;

import com.bulanda.shop.order.domain.OrderId;

public class EmptyOrderException extends OrderException {
    public EmptyOrderException(OrderId orderId) {
        super("EMPTY_ORDER", "Order %s has no lines".formatted(orderId.value()));
    }
}
