package com.krikbuzz.live.exception;

public class UnanswerableQuestionException extends RuntimeException {

    public UnanswerableQuestionException() {
        super("The question cannot be answered from the available match statistics");
    }
}
