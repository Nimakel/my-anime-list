package com.animelist.exception;

public class InvalidInvitationException extends RuntimeException {
    public InvalidInvitationException() {
        super("The invitation does not exist, has expired or is already used");
    }
}
