package com.rag.kbmanager.exception;

/**
 * Thrown when text cleaning fails.
 */
public class TextCleaningException extends RuntimeException {

    public TextCleaningException(String message) {
        super(message);
    }

    public TextCleaningException(String message, Throwable cause) {
        super(message, cause);
    }
}
