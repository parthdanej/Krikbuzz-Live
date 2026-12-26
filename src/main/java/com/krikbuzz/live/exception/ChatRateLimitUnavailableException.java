package com.krikbuzz.live.exception;

public class ChatRateLimitUnavailableException extends RuntimeException {

    public ChatRateLimitUnavailableException(Throwable cause) {
        super("Chat rate limiting is temporarily unavailable", cause);
    }
}
