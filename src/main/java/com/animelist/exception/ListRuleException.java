package com.animelist.exception;

/**
 * The change breaks a rule of the personal list. The message is shown to the user.
 */
public class ListRuleException extends RuntimeException {
    public ListRuleException(String message) {
        super(message);
    }
}
