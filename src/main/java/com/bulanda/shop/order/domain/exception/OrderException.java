package com.bulanda.shop.order.domain.exception;

public abstract class OrderException extends RuntimeException {

    private final String code;

    protected OrderException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() { return code; }
}
