package com.krikbuzz.live.exception;

public class GeminiContentBlockedException extends RuntimeException {

    public GeminiContentBlockedException() {
        super("Gemini blocked the content");
    }
}
