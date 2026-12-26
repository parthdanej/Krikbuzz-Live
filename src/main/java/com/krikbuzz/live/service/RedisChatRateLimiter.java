package com.krikbuzz.live.service;

import com.krikbuzz.live.exception.ChatRateLimitExceededException;
import com.krikbuzz.live.exception.ChatRateLimitUnavailableException;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Component
public class RedisChatRateLimiter {

    private static final int MAX_MESSAGES = 5;
    private static final long WINDOW_MILLIS = 10_000L;
    private static final DefaultRedisScript<Long> CHECK_AND_RECORD = new DefaultRedisScript<>("""
            local key = KEYS[1]
            local redisTime = redis.call('TIME')
            local now = tonumber(redisTime[1]) * 1000 + math.floor(tonumber(redisTime[2]) / 1000)
            local window = tonumber(ARGV[2])
            local cutoff = now - window
            local maximum = tonumber(ARGV[1])
            redis.call('ZREMRANGEBYSCORE', key, '-inf', cutoff)
            if redis.call('ZCARD', key) >= maximum then
                return 0
            end
            redis.call('ZADD', key, now, ARGV[3])
            redis.call('PEXPIRE', key, window)
            return 1
            """, Long.class);

    private final StringRedisTemplate redisTemplate;

    public RedisChatRateLimiter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void check(UUID userId) {
        Long result;
        try {
            result = Objects.requireNonNull(redisTemplate.execute(
                    Objects.requireNonNull(CHECK_AND_RECORD),
                    Objects.requireNonNull(List.of("chat:rate-limit:user:" + userId)),
                    Integer.toString(MAX_MESSAGES),
                    Long.toString(WINDOW_MILLIS),
                    UUID.randomUUID().toString()),
                    "Redis did not return a rate-limit decision");
        } catch (DataAccessException | NullPointerException exception) {
            throw new ChatRateLimitUnavailableException(exception);
        }

        if (result == 0L) {
            throw new ChatRateLimitExceededException();
        }
        if (result != 1L) {
            throw new ChatRateLimitUnavailableException(
                    new IllegalStateException("Redis returned an invalid rate-limit decision"));
        }
    }
}
