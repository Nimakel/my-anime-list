package com.animelist.exception;

/** The uploaded file is not a list of titles. The message is shown to the user. */
public class ListFileException extends RuntimeException {
    public ListFileException(String message) {
        super(message);
    }
}
