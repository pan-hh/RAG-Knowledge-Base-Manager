package com.rag.kbmanager.cleaner;

import com.rag.kbmanager.model.ParsedPage;

import java.util.List;

/**
 * Strategy interface for cleaning extracted text.
 * <p>
 * Implementations handle:
 * <ul>
 *   <li>Removing duplicate whitespace</li>
 *   <li>Removing garbled / non-printable characters</li>
 *   <li>Merging broken lines split across line breaks</li>
 *   <li>Preserving natural paragraph boundaries</li>
 * </ul>
 */
public interface TextCleaner {

    /**
     * Cleans a single block of raw text.
     *
     * @param rawText the text to clean
     * @return cleaned text
     * @throws com.rag.kbmanager.exception.TextCleaningException if cleaning fails
     */
    String clean(String rawText);

    /**
     * Cleans a list of parsed pages, returning cleaned pages in order.
     *
     * @param pages list of parsed pages
     * @return list of cleaned page texts (same order)
     */
    List<String> cleanPages(List<ParsedPage> pages);
}
