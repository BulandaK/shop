package com.bulanda.shop.order.application.query;

import com.bulanda.shop.order.application.port.OrderRepository;
import com.bulanda.shop.order.domain.Order;
import com.bulanda.shop.order.domain.exception.OrderNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetOrderHandler {

    private final OrderRepository orderRepository;

    public OrderView handle(GetOrderQuery query) {
        Order order = orderRepository.findById(query.orderId())
                .orElseThrow(() -> new OrderNotFoundException(query.orderId()));
        order.ensureOwnedBy(query.customerId());
        return OrderView.of(order);
    }
}
