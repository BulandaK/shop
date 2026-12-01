# Blokady produktów w koszyku: analiza

## Wymaganie

- Produkt dodany do koszyka jest blokowany, więc nikt inny nie może go równolegle zarezerwować.
- Po 15 minutach bez aktywności blokada wygasa, a koszyk jest usuwany.

Blokada obejmuje **ilość sztuk**, a nie cały produkt. Produkt ma `availableCount`, więc suma
blokad wszystkich koszyków nie może przekroczyć stanu magazynowego. Przy `availableCount = 1`
sprowadza się to do klasycznej blokady wyłącznej („tylko jeden koszyk ma ten produkt”).

## Opcja A: blokada w domenie produktów

Serwis produktów utrzymuje rezerwacje, np. w kolumnie `reserved` lub w tabeli `reservation` w Postgresie.
Koszyk przed dodaniem pozycji woła `POST /api/v1/products/{id}/reservations`.

**Zalety**
- Stan magazynowy i rezerwacje mają jedno źródło prawdy. Dostępność da się liczyć w tej samej
  transakcji SQL co `availableCount`.
- Rezerwacje widzą też inne kanały sprzedaży, które nie przechodzą przez koszyk.
- Zmiana `availableCount`, np. dostawa albo korekta, od razu uwzględnia istniejące rezerwacje.

**Wady**
- Zmiana koszyka i rezerwacja to dwa zapisy w dwóch systemach, czyli transakcja rozproszona.
  Jeśli rezerwacja się uda, a zapis koszyka nie (koszyk właśnie zatwierdzony na innym urządzeniu),
  trzeba ją kompensować (saga). Przy awarii między krokami zostaje osierocona rezerwacja.
- Wygasanie po 15 minutach dotyczy cyklu życia koszyka, ale musiałby je obsługiwać serwis produktów.
  Musiałby znać pojęcie koszyka i jego aktywności, a każda zmiana koszyka wymagałaby przedłużenia
  rezerwacji przez HTTP.
- Każde dodanie i usunięcie oznacza dodatkowe wywołanie HTTP i zapis w relacyjnej bazie z blokadą wiersza.
  Popularny produkt staje się wąskim gardłem (`SELECT … FOR UPDATE`).
- Dostępność koszyka zależy od dostępności serwisu produktów także przy usuwaniu pozycji.

## Opcja B: blokada w domenie koszyka (wybrana)

Koszyk w Redisie trzyma `product:{id}:locks` (hash `cartId -> ilość`).
Dostępność liczy skrypt Lua, który atomowo:
1. sprawdza status i ważność koszyka,
2. sumuje blokady **niewygasłych** koszyków,
3. porównuje sumę ze stanem magazynowym pobranym z serwisu produktów,
4. zmienia ilość w koszyku i blokadę,
5. przesuwa czas wygaśnięcia koszyka.

**Zalety**
- Zmiana koszyka i blokada to jeden atomowy skrypt. Nie ma transakcji rozproszonej ani kompensacji,
  więc nie da się mieć pozycji bez blokady ani blokady bez pozycji.
- Wygasanie wynika wprost z cyklu życia koszyka. Jeden `ZADD carts:expiry` przedłuża wszystkie
  blokady koszyka, a blokada wygasłego koszyka przestaje się liczyć dokładnie po 15 minutach,
  zanim jeszcze sprzątanie ją usunie.
- Redis jest jednowątkowy i trzyma dane w pamięci, więc liczniki często zmieniane przez wielu
  użytkowników nie blokują bazy produktów.
- Serwis produktów zostaje prosty i nie zna koszyków. Koszyk korzysta tylko z jego kontraktu HTTP
  (cena, `availableCount`).

**Wady**
- Stan magazynowy jest odczytywany przez HTTP przed skryptem, więc to migawka. Jeśli `availableCount`
  zmaleje w międzyczasie, wcześniejsze blokady mogą chwilowo przekraczać nowy stan.
  Ostateczną weryfikację musi zrobić realizacja zamówienia.
- Rezerwacje nie są widoczne dla kanałów sprzedaży omijających koszyk.
- Skrypt dotyka kluczy koszyka i produktu naraz, więc wymaga jednej instancji głównej Redisa
  (z replikami / Sentinel). W Redis Cluster te klucze trafiłyby do różnych slotów.

## Uzasadnienie wyboru

Oba wymagania (blokada od momentu dodania do koszyka, wygaśnięcie razem z koszykiem po 15 minutach
nieaktywności) opisują **cykl życia koszyka**. Właściciel tego cyklu, czyli koszyk, może zrobić
zmianę i blokadę atomowo w jednej operacji. Spełnia to też wymaganie spójności dla wielu urządzeń
bez rozproszonej transakcji. Wady opcji B dotyczą przekazania rezerwacji dalej, do realizacji
zamówienia. Na to jest okno opisane niżej.

## Jak to działa

| Klucz | Typ | Zawartość |
|---|---|---|
| `carts:expiry` | sorted set | `cartId`, score = `expiresAt` w ms (indeks wygasania) |
| `product:{id}:locks` | hash | `cartId -> zablokowana ilość` |

- **Dodanie** (`change-quantity.lua`, `delta > 0`): jeśli
  `zablokowane przez inne niewygasłe koszyki + moje + delta > availableCount`, odpowiedź to `409 PRODUCT_LOCKED`.
- **Usunięcie** (`delta < 0`): zmniejsza blokadę, a przy ilości 0 usuwa ją całkiem.
- **Każda zmiana** ustawia `expiresAt = teraz + 15 min` (wygasanie liczone od ostatniej modyfikacji).
- **Zatwierdzenie** (`checkout.lua`): koszyk dostaje status `CHECKED_OUT`, a blokady zostają przez kolejne
  15 minut. To okno, w którym proces realizacji zamówienia przejmuje rezerwację, czyli zdejmuje stan magazynowy.
- **Sprzątanie** (`CartExpiryScheduler`, co 30 s): `ZRANGEBYSCORE carts:expiry -inf now` zwraca wygasłe koszyki.
  `release-expired-cart.lua` atomowo usuwa koszyk i jego blokady. Może działać na wielu instancjach
  aplikacji naraz, bo skrypt najpierw sprawdza, czy koszyk nadal jest wygasły.
