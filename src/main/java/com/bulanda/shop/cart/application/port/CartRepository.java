package com.bulanda.shop.cart.application.port;

import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.ProductId;
import com.bulanda.shop.cart.domain.UserId;
import com.bulanda.shop.cart.domain.event.CartCheckedOut;
import com.bulanda.shop.cart.domain.event.CartCreated;
import com.bulanda.shop.cart.domain.event.ItemAdded;
import com.bulanda.shop.cart.domain.event.ItemRemoved;

import java.time.Instant;
import java.util.List;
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

    /**
     * Atomowo zwiększa ilość produktu i blokuje dodane sztuki dla tego koszyka.
     * Rzuca wyjątek, jeśli koszyk nie jest otwarty, wygasł albo po dodaniu suma blokad
     * wszystkich niewygasłych koszyków przekroczyłaby {@code availableCount}.
     */
    void addItem(ItemAdded event, long availableCount);

    /** Atomowo zmniejsza ilość produktu (usuwa go przy ilości ≤ 0) i zwalnia odpowiednie blokady. */
    void removeItem(ItemRemoved event);

    /**
     * Atomowo zamyka koszyk i zwraca jego zawartość z chwili zamknięcia.
     * Zlecenie powstaje z tej zawartości, a nie z wcześniej wczytanej kopii agregatu.
     */
    Map<ProductId, Integer> checkout(CartCheckedOut event);

    /** Koszyki, których czas życia minął przed {@code now} (najwyżej {@code limit} sztuk). */
    List<CartId> findExpired(Instant now, int limit);

    /**
     * Usuwa wygasły koszyk razem z jego blokadami produktów.
     * Zwraca {@code false}, jeśli koszyk nie jest już wygasły albo usunęła go inna instancja.
     */
    boolean deleteExpired(CartId id, Instant now);
}
