package com.vinsguru.user.exceptions;

public class InsufficientBalanceException extends RuntimeException {
    public static final String  MESSAGE = "User [id=%d] doesn't have enough funds to complete the transaction";

    public InsufficientBalanceException(Integer userId) {
        super(MESSAGE.formatted(userId));
    }
}
