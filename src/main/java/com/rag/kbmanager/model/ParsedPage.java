package com.rag.kbmanager.model;

/**
 * Represents the parsed text content of a single PDF page.
 */
public class ParsedPage {

    private final int pageNumber;
    private final String text;

    public ParsedPage(int pageNumber, String text) {
        this.pageNumber = pageNumber;
        this.text = text != null ? text : "";
    }

    public int getPageNumber() { return pageNumber; }
    public String getText() { return text; }

    public boolean isBlank() {
        return text.isBlank();
    }
}
