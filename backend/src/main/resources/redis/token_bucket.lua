-- Atomic Token Bucket Rate Limiter for Redis
-- KEYS[1] = bucket key (e.g. rl:tb:rule1:clientA)
-- ARGV[1] = capacity (max burst tokens)
-- ARGV[2] = refill_rate (tokens per second, decimal)
-- ARGV[3] = now_ms (current epoch milliseconds)
-- ARGV[4] = requested (tokens requested, typically 1)
-- ARGV[5] = ttl_seconds (idle expiration in seconds)
-- Returns: { allowed (1|0), remaining_tokens (int), reset_after_ms (int), retry_after_ms (int) }

local key = KEYS[1]
local capacity = tonumber(ARGV[1])
local refill_rate = tonumber(ARGV[2])
local now_ms = tonumber(ARGV[3])
local requested = tonumber(ARGV[4])
local ttl_seconds = tonumber(ARGV[5])

local data = redis.call('HMGET', key, 'tokens', 'last_refill')
local current_tokens = tonumber(data[1])
local last_refill = tonumber(data[2])

if current_tokens == nil or last_refill == nil then
    current_tokens = capacity
    last_refill = now_ms
else
    local elapsed_ms = math.max(0, now_ms - last_refill)
    local added_tokens = (elapsed_ms / 1000.0) * refill_rate
    current_tokens = math.min(capacity, current_tokens + added_tokens)
    last_refill = now_ms
end

local allowed = 0
local remaining = current_tokens
local retry_after_ms = 0

if current_tokens >= requested then
    allowed = 1
    remaining = current_tokens - requested
else
    allowed = 0
    if refill_rate > 0 then
        local deficit = requested - current_tokens
        retry_after_ms = math.ceil((deficit / refill_rate) * 1000.0)
    else
        retry_after_ms = ttl_seconds * 1000
    end
end

local reset_after_ms = 0
if refill_rate > 0 and remaining < capacity then
    reset_after_ms = math.ceil(((capacity - remaining) / refill_rate) * 1000.0)
end

redis.call('HSET', key, 'tokens', tostring(remaining), 'last_refill', tostring(last_refill))
redis.call('EXPIRE', key, ttl_seconds)

return { allowed, math.floor(remaining), reset_after_ms, retry_after_ms }
