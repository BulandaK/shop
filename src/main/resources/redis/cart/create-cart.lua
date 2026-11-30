-- Tworzy koszyk i wskaźnik użytkownika na ten koszyk w jednym atomowym kroku.
-- KEYS[1] = cart:{cartId}          (hash z metadanymi)
-- KEYS[2] = user:{userId}:cart     (string -> cartId)
-- ARGV[1] = cartId, ARGV[2] = userId, ARGV[3] = createdAt, ARGV[4] = expiresAt
redis.call('HSET', KEYS[1], 'userId', ARGV[2], 'status', 'OPEN', 'createdAt', ARGV[3], 'expiresAt', ARGV[4])
redis.call('SET', KEYS[2], ARGV[1])
return 'OK'
