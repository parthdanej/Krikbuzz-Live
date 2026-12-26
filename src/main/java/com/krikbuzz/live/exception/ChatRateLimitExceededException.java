package com.krikbuzz.live.exception;

public class ChatRateLimitExceededException extends RuntimeException {

    public ChatRateLimitExceededException() {
        super("Chat rate limit exceeded");
    }
}
