package com.bulanda.shop.order.domain.exception;

import com.bulanda.shop.order.domain.OrderId;
import com.bulanda.shop.order.domain.OrderStatus;

public class InvalidOrderStateException extends OrderException {
    public InvalidOrderStateException(OrderId orderId, OrderStatus actual, OrderStatus expected) {
        super("INVALID_ORDER_STATE", "Order %s is %s, expected %s".formatted(orderId.value(), actual, expected));
    }
}
