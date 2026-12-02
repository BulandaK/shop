package com.bulanda.shop.order.application.query;

import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.OrderId;

public record GetOrderQuery(CustomerId customerId, OrderId orderId) {
}
