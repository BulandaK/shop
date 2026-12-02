package com.bulanda.shop.order.application.query;

import com.bulanda.shop.order.application.port.OrderRepository;
import com.bulanda.shop.order.domain.CustomerId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListOrdersHandler {

    private final OrderRepository orderRepository;

    public List<OrderView> handle(CustomerId customerId) {
        return orderRepository.findByCustomer(customerId).stream().map(OrderView::of).toList();
    }
}
