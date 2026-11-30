package com.bulanda.shop.cart.api;

import com.bulanda.shop.cart.api.dto.AddItemRequest;
import com.bulanda.shop.cart.api.dto.CreateCartResponse;
import com.bulanda.shop.cart.application.command.*;
import com.bulanda.shop.cart.application.query.CartView;
import com.bulanda.shop.cart.application.query.GetCartHandler;
import com.bulanda.shop.cart.application.query.GetCartQuery;
import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.ProductId;
import com.bulanda.shop.cart.domain.UserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST API koszyka. Użytkownik jest identyfikowany nagłówkiem {@value #USER_HEADER}.
 * Kontroler tylko tłumaczy HTTP na komendy/zapytania (CQRS) — logika jest w handlerach.
 */
@RestController
@RequestMapping("/api/v1/carts")
@RequiredArgsConstructor
public class CartController {

    static final String USER_HEADER = "X-User-Id";

    private final CreateCartHandler createCartHandler;
    private final AddItemHandler addItemHandler;
    private final RemoveItemHandler removeItemHandler;
    private final CheckoutHandler checkoutHandler;
    private final GetCartHandler getCartHandler;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateCartResponse create(@RequestHeader(USER_HEADER) String userId) {
        CartId cartId = createCartHandler.handle(new CreateCartCommand(new UserId(userId)));
        return new CreateCartResponse(cartId.value());
    }

    @PostMapping("/{cartId}/items")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addItem(@RequestHeader(USER_HEADER) String userId,
                        @PathVariable UUID cartId,
                        @RequestBody @Validated AddItemRequest request) {
        addItemHandler.handle(new AddItemCommand(new UserId(userId), new CartId(cartId),
                new ProductId(request.productId()), request.quantity()));
    }

    @DeleteMapping("/{cartId}/items/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@RequestHeader(USER_HEADER) String userId,
                           @PathVariable UUID cartId,
                           @PathVariable Long productId,
                           @RequestParam(defaultValue = "1") int quantity) {
        removeItemHandler.handle(new RemoveItemCommand(new UserId(userId), new CartId(cartId),
                new ProductId(productId), quantity));
    }

    @GetMapping("/{cartId}")
    public CartView get(@RequestHeader(USER_HEADER) String userId, @PathVariable UUID cartId) {
        return getCartHandler.handle(new GetCartQuery(new UserId(userId), new CartId(cartId)));
    }

    @PostMapping("/{cartId}/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderRequest checkout(@RequestHeader(USER_HEADER) String userId, @PathVariable UUID cartId) {
        return checkoutHandler.handle(new CheckoutCommand(new UserId(userId), new CartId(cartId)));
    }
}
