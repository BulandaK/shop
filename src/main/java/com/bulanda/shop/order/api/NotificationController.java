package com.bulanda.shop.order.api;

import com.bulanda.shop.order.application.query.ListNotificationsHandler;
import com.bulanda.shop.order.application.query.NotificationView;
import com.bulanda.shop.order.domain.CustomerId;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Powiadomienia użytkownika, od najnowszych. */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final ListNotificationsHandler listNotificationsHandler;

    @GetMapping
    public List<NotificationView> list(@RequestHeader(OrderController.USER_HEADER) String userId) {
        return listNotificationsHandler.handle(new CustomerId(userId));
    }
}
