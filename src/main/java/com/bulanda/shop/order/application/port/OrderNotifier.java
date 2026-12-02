package com.bulanda.shop.order.application.port;

import com.bulanda.shop.order.domain.event.OrderProcessingStarted;

/** Port wysyłki powiadomień do klienta. Kanał (log, skrzynka w Redisie, e-mail, SMS) to szczegół adaptera. */
public interface OrderNotifier {
    void processingStarted(OrderProcessingStarted event);
}
