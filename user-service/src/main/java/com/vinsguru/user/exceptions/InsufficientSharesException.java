package com.vinsguru.user.exceptions;

public class InsufficientSharesException extends RuntimeException {
    public static final String MESSAGE = "User [id=%d] doesn't have enough shares to complete the transaction";

    public InsufficientSharesException(Integer userId) {
        super(MESSAGE.formatted(userId));
    }
}
