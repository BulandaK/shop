package com.bulanda.shop.cart.application.pricing;

import java.math.BigDecimal;
import java.util.List;

public record PricedCart(List<PricedLine> lines, BigDecimal total) {
}
