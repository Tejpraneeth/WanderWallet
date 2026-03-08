package com.wanderwallet.exception;

public class AiRateLimitException extends AiApiException {
    public AiRateLimitException(String message) {
        super(message);
    }
    public AiRateLimitException(String message, Throwable cause) {
        super(message, cause);
    }
}
