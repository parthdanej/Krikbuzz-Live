package com.krikbuzz.live.exception;

public class ChatModerationRejectedException extends RuntimeException {

    public ChatModerationRejectedException() {
        super("Message was rejected by chat moderation");
    }
}
