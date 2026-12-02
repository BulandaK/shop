package com.bulanda.shop.order.application.query;

import com.bulanda.shop.order.application.port.NotificationInbox;
import com.bulanda.shop.order.domain.CustomerId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListNotificationsHandler {

    static final int LIMIT = 50;

    private final NotificationInbox notificationInbox;

    public List<NotificationView> handle(CustomerId customerId) {
        return notificationInbox.latest(customerId, LIMIT);
    }
}
