package com.bulanda.shop.order.api;

import com.bulanda.shop.order.domain.exception.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackageClasses = OrderController.class)
public class OrderExceptionHandler {

    @ExceptionHandler(OrderException.class)
    ProblemDetail handle(OrderException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(statusFor(ex), ex.getMessage());
        problem.setProperty("code", ex.code());
        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleValidation(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    private static HttpStatus statusFor(OrderException ex) {
        return switch (ex) {
            case OrderNotFoundException e -> HttpStatus.NOT_FOUND;
            case OrderAccessDeniedException e -> HttpStatus.FORBIDDEN;
            case InvalidOrderStateException e -> HttpStatus.CONFLICT;
            case EmptyOrderException e -> HttpStatus.UNPROCESSABLE_ENTITY;
            default -> HttpStatus.BAD_REQUEST;
        };
    }
}
