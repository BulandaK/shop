package com.bulanda.shop.cart.application.port;

import com.bulanda.shop.cart.application.command.OrderRequest;

/** Port, przez który koszyk przekazuje wygenerowane zlecenie dalej (np. do domeny zamówień). */
public interface OrderRequestPublisher {
    void publish(OrderRequest orderRequest);
}
