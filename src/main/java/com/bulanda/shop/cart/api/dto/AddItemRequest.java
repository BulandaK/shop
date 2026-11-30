package com.bulanda.shop.cart.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddItemRequest(@NotNull @Positive Long productId, @Positive int quantity) {
}
