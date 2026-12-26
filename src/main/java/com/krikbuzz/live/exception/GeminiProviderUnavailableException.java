package com.krikbuzz.live.exception;

public class GeminiProviderUnavailableException extends RuntimeException {

    public GeminiProviderUnavailableException() {
        this("Gemini is temporarily unavailable", null);
    }

    public GeminiProviderUnavailableException(Throwable cause) {
        this("Gemini is temporarily unavailable", cause);
    }

    public GeminiProviderUnavailableException(String message) {
        this(message, null);
    }

    public GeminiProviderUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
