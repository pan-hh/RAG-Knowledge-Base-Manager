package com.rag.kbmanager.exception;

/**
 * Thrown when PDF parsing fails for any reason.
 */
public class PdfParsingException extends RuntimeException {

    public PdfParsingException(String message) {
        super(message);
    }

    public PdfParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
