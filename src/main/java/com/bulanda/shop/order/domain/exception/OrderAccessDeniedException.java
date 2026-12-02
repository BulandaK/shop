package com.bulanda.shop.order.domain.exception;

import com.bulanda.shop.order.domain.OrderId;

public class OrderAccessDeniedException extends OrderException {
    public OrderAccessDeniedException(OrderId orderId) {
        super("ORDER_ACCESS_DENIED", "Access to order %s denied".formatted(orderId.value()));
    }
}
