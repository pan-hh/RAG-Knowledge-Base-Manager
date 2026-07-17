package com.rag.kbmanager.model;

import java.util.List;

/**
 * Contains the result of parsing a PDF document,
 * including per-page text and document metadata.
 */
public class ParseResult {

    private final String documentId;
    private final int pageCount;
    private final List<ParsedPage> pages;

    public ParseResult(String documentId, int pageCount, List<ParsedPage> pages) {
        this.documentId = documentId;
        this.pageCount = pageCount;
        this.pages = pages;
    }

    public String getDocumentId() { return documentId; }
    public int getPageCount() { return pageCount; }
    public List<ParsedPage> getPages() { return pages; }

    /**
     * Returns the concatenated text of all non-blank pages.
     */
    public String getFullText() {
        StringBuilder sb = new StringBuilder();
        for (ParsedPage page : pages) {
            if (!page.isBlank()) {
                sb.append(page.getText()).append("\n\n");
            }
        }
        return sb.toString().trim();
    }

    /**
     * Returns the text of a specific page (1-based).
     */
    public String getPageText(int pageNumber) {
        return pages.stream()
                .filter(p -> p.getPageNumber() == pageNumber)
                .findFirst()
                .map(ParsedPage::getText)
                .orElse("");
    }
}
