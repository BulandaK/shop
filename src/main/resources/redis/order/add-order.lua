-- Zapisuje zamówienie tylko, jeśli jeszcze nie istnieje, i dopisuje je do indeksu klienta — atomowo.
-- KEYS[1] = order:{orderId}          (string z JSON-em zamówienia)
-- KEYS[2] = user:{userId}:orders     (sorted set: orderId, score = placedAt w ms)
-- ARGV[1] = JSON zamówienia, ARGV[2] = placedAt (ms), ARGV[3] = orderId
-- Zwraca 1, gdy zapisano nowe zamówienie, 0 — gdy to duplikat.
if redis.call('SET', KEYS[1], ARGV[1], 'NX') then
    redis.call('ZADD', KEYS[2], ARGV[2], ARGV[3])
    return 1
end
return 0
