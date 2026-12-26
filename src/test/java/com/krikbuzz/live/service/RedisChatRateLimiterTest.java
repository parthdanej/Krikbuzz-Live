package com.krikbuzz.live.service;

import com.krikbuzz.live.exception.ChatRateLimitExceededException;
import com.krikbuzz.live.exception.ChatRateLimitUnavailableException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("null")
class RedisChatRateLimiterTest {

    @Test
    void acceptsRequestsRedisAdmits() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                org.mockito.ArgumentMatchers.<List<String>>any(),
                any(Object[].class)))
                .thenReturn(1L);
        UUID userId = UUID.randomUUID();

        assertDoesNotThrow(() -> new RedisChatRateLimiter(redisTemplate).check(userId));

        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(redisTemplate).execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of("chat:rate-limit:user:" + userId)),
                arguments.capture());
        assertEquals("5", arguments.getValue()[0]);
        assertEquals("10000", arguments.getValue()[1]);
    }

    @Test
    void rejectsRequestsRedisIdentifiesAsOverLimit() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                org.mockito.ArgumentMatchers.<List<String>>any(),
                any(Object[].class)))
                .thenReturn(0L);

        assertThrows(ChatRateLimitExceededException.class,
                () -> new RedisChatRateLimiter(redisTemplate).check(UUID.randomUUID()));
    }

    @Test
    void failsClosedWhenRedisCannotProvideADecision() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                org.mockito.ArgumentMatchers.<List<String>>any(),
                any(Object[].class)))
                .thenThrow(new DataAccessResourceFailureException("Redis unavailable"));

        assertThrows(ChatRateLimitUnavailableException.class,
                () -> new RedisChatRateLimiter(redisTemplate).check(UUID.randomUUID()));
    }
}
