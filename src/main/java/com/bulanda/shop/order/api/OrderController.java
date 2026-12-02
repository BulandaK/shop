package com.bulanda.shop.order.api;

import com.bulanda.shop.order.application.query.GetOrderHandler;
import com.bulanda.shop.order.application.query.GetOrderQuery;
import com.bulanda.shop.order.application.query.ListOrdersHandler;
import com.bulanda.shop.order.application.query.OrderView;
import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.OrderId;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** REST API zamówień (tylko odczyt — zamówienia powstają z zatwierdzonych koszyków). */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    static final String USER_HEADER = "X-User-Id";

    private final GetOrderHandler getOrderHandler;
    private final ListOrdersHandler listOrdersHandler;

    @GetMapping
    public List<OrderView> list(@RequestHeader(USER_HEADER) String userId) {
        return listOrdersHandler.handle(new CustomerId(userId));
    }

    @GetMapping("/{orderId}")
    public OrderView get(@RequestHeader(USER_HEADER) String userId, @PathVariable UUID orderId) {
        return getOrderHandler.handle(new GetOrderQuery(new CustomerId(userId), new OrderId(orderId)));
    }
}
