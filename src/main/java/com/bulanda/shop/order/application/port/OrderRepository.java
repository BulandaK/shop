package com.bulanda.shop.order.application.port;

import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.Order;
import com.bulanda.shop.order.domain.OrderId;

import java.util.List;
import java.util.Optional;

public interface OrderRepository {

    /**
     * Zapisuje zamówienie tylko, jeśli zamówienia o tym id jeszcze nie ma (atomowo).
     * @return {@code false}, gdy zamówienie już istniało — to samo zlecenie przyszło drugi raz
     */
    boolean addIfAbsent(Order order);

    Optional<Order> findById(OrderId id);

    /** Zamówienia klienta, od najnowszych. */
    List<Order> findByCustomer(CustomerId customerId);
}
