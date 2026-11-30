package com.bulanda.shop.cart.application.query;

import com.bulanda.shop.cart.application.pricing.PricedLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Model odczytu koszyka (strona query w CQRS) — płaskie typy, gotowe do wysłania klientowi. */
public record CartView(UUID cartId, String status, Instant expiresAt, List<PricedLine> lines, BigDecimal total) {
}
