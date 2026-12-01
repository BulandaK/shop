-- Tworzy koszyk, wskaźnik użytkownika i wpis w indeksie wygasania — w jednym atomowym kroku.
-- KEYS[1] = cart:{cartId}          (hash z metadanymi)
-- KEYS[2] = user:{userId}:cart     (string -> cartId)
-- KEYS[3] = carts:expiry           (sorted set: cartId, score = expiresAt w ms)
-- ARGV[1] = cartId, ARGV[2] = userId, ARGV[3] = createdAt, ARGV[4] = expiresAt (ms)
redis.call('HSET', KEYS[1], 'userId', ARGV[2], 'status', 'OPEN', 'createdAt', ARGV[3])
redis.call('SET', KEYS[2], ARGV[1])
redis.call('ZADD', KEYS[3], ARGV[4], ARGV[1])
return 'OK'
