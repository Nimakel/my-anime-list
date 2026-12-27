package com.animelist.exception;

/** A change of an account that is not allowed. The message is shown to the user. */
public class AccountException extends RuntimeException {
    public AccountException(String message) {
        super(message);
    }
}
