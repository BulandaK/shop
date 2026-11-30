package com.bulanda.shop.cart.application.port;

import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.ProductId;
import com.bulanda.shop.cart.domain.UserId;
import com.bulanda.shop.cart.domain.event.CartCheckedOut;
import com.bulanda.shop.cart.domain.event.CartCreated;
import com.bulanda.shop.cart.domain.event.ItemAdded;
import com.bulanda.shop.cart.domain.event.ItemRemoved;

import java.util.Map;
import java.util.Optional;

/**
 * Port zapisu koszyka.
 * <p>
 * Repozytorium NIE zapisuje całego agregatu ({@code save(Cart)}), tylko nakłada pojedyncze
 * zdarzenia domenowe jako atomowe zmiany. Dzięki temu dwa urządzenia modyfikujące ten sam
 * koszyk nie nadpisują sobie nawzajem stanu (brak problemu "lost update").
 */
public interface CartRepository {

    Optional<Cart> findById(CartId id);

    /** Ostatni koszyk utworzony przez użytkownika (może być już wygasły — sprawdza to wywołujący). */
    Optional<CartId> findOpenCartOf(UserId userId);

    void create(CartCreated event);

    /** Atomowo zwiększa ilość produktu; rzuca wyjątek, jeśli koszyk nie jest już otwarty. */
    void addItem(ItemAdded event);

    /** Atomowo zmniejsza ilość produktu i usuwa go przy ilości ≤ 0. */
    void removeItem(ItemRemoved event);

    /**
     * Atomowo zamyka koszyk i zwraca jego zawartość z chwili zamknięcia.
     * Zlecenie powstaje z tej zawartości, a nie z wcześniej wczytanej kopii agregatu.
     */
    Map<ProductId, Integer> checkout(CartCheckedOut event);
}
