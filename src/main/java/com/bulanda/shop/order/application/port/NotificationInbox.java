package com.bulanda.shop.order.application.port;

import com.bulanda.shop.order.application.query.NotificationView;
import com.bulanda.shop.order.domain.CustomerId;

import java.util.List;

/** Odczyt powiadomień klienta (strona query). */
public interface NotificationInbox {
    List<NotificationView> latest(CustomerId customerId, int limit);
}
