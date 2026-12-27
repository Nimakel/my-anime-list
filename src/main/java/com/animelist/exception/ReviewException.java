package com.animelist.exception;

/**
 * The review can't be saved. The message is shown to the user.
 */
public class ReviewException extends RuntimeException {
    public ReviewException(String message) {
        super(message);
    }
}
