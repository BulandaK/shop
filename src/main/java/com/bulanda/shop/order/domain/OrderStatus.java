package com.bulanda.shop.order.domain;

public enum OrderStatus {
    /** Zamówienie przyjęte, jeszcze nie realizowane. */
    PLACED,
    /** Rozpoczęto realizację — klient dostaje o tym powiadomienie. */
    PROCESSING
}
