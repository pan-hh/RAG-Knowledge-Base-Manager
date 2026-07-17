package com.rag.kbmanager.parser;

import com.rag.kbmanager.model.ParseResult;

import java.io.InputStream;

/**
 * Strategy interface for parsing PDF documents.
 * Implementations extract text content from PDF files
 * and return structured per-page results.
 */
public interface PdfParser {

    /**
     * Parses a PDF from the given input stream and returns structured page content.
     *
     * @param documentId unique identifier for the document
     * @param inputStream stream of the PDF file
     * @return structured parse result with per-page text
     * @throws com.rag.kbmanager.exception.PdfParsingException if parsing fails
     */
    ParseResult parse(String documentId, InputStream inputStream);
}
