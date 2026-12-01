-- Usuwa wygasły koszyk i zwalnia wszystkie jego blokady produktów (atomowo).
-- Sprawdza ponownie wygaśnięcie: jeśli koszyk w międzyczasie został przedłużony albo usunięty
-- przez inną instancję aplikacji, nic nie robi i zwraca 0 — można bezpiecznie wołać równolegle.
-- Wygasłego koszyka nie da się już zmienić (każdy skrypt sprawdza wygaśnięcie), więc lista
-- produktów przekazana w KEYS[5..] odczytana chwilę wcześniej jest aktualna.
-- KEYS[1] = carts:expiry, KEYS[2] = cart:{cartId}, KEYS[3] = cart:{cartId}:items,
-- KEYS[4] = user:{userId}:cart, KEYS[5..] = product:{productId}:locks dla każdego produktu w koszyku
-- ARGV[1] = cartId, ARGV[2] = now (ms)
local expiresAt = tonumber(redis.call('ZSCORE', KEYS[1], ARGV[1]))
if not expiresAt or expiresAt > tonumber(ARGV[2]) then return 0 end

for i = 5, #KEYS do
    redis.call('HDEL', KEYS[i], ARGV[1])
end
if redis.call('GET', KEYS[4]) == ARGV[1] then
    redis.call('DEL', KEYS[4])
end
redis.call('DEL', KEYS[2], KEYS[3])
redis.call('ZREM', KEYS[1], ARGV[1])
return 1
