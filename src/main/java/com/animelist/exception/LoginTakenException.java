package com.animelist.exception;

public class LoginTakenException extends RuntimeException {
    public LoginTakenException() {
        super("The login is already taken");
    }
}
