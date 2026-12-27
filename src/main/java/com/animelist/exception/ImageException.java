package com.animelist.exception;

/**
 * The picture can't be used. The message is shown to the user.
 */
public class ImageException extends RuntimeException {
    public ImageException(String message) {
        super(message);
    }
}
