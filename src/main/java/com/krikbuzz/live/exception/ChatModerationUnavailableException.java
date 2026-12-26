package com.krikbuzz.live.exception;

public class ChatModerationUnavailableException extends GeminiProviderUnavailableException {

    public ChatModerationUnavailableException() {
        super("Chat moderation is temporarily unavailable");
    }

    public ChatModerationUnavailableException(Throwable cause) {
        super("Chat moderation is temporarily unavailable", cause);
    }
}
