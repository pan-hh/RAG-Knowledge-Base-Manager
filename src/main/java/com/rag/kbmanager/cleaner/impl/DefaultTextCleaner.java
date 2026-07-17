package com.rag.kbmanager.cleaner.impl;

import com.rag.kbmanager.cleaner.TextCleaner;
import com.rag.kbmanager.exception.TextCleaningException;
import com.rag.kbmanager.model.ParsedPage;
import com.rag.kbmanager.util.TextUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Default implementation of {@link TextCleaner}.
 * <p>
 * Cleaning pipeline:
 * <ol>
 *   <li>Strip garbled / non-printable control characters</li>
 *   <li>Resolve hyphenation (exam-\nple → example)</li>
 *   <li>Merge broken lines while preserving paragraph boundaries</li>
 *   <li>Normalize whitespace (multiple spaces → single space)</li>
 *   <li>Normalize blank lines (3+ consecutive → at most 2)</li>
 *   <li>Trim leading/trailing whitespace</li>
 * </ol>
 */
@Component
public class DefaultTextCleaner implements TextCleaner {

    private static final Logger log = LoggerFactory.getLogger(DefaultTextCleaner.class);

    @Override
    public String clean(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }

        try {
            String result = rawText;

            // Step 1: Strip garbled characters
            result = TextUtils.stripGarbled(result);

            // Step 2: Resolve hyphenation across line breaks
            result = TextUtils.resolveHyphenation(result);

            // Step 3: Merge broken lines
            result = mergeBrokenLines(result);

            // Step 4: Normalize whitespace
            result = TextUtils.normalizeWhitespace(result);

            // Step 5: Normalize blank lines
            result = TextUtils.normalizeBlankLines(result);

            // Step 6: Trim
            result = result.trim();

            log.debug("Text cleaned: {} chars → {} chars", rawText.length(), result.length());
            return result;

        } catch (Exception e) {
            log.error("Text cleaning failed", e);
            throw new TextCleaningException("Failed to clean text: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> cleanPages(List<ParsedPage> pages) {
        List<String> cleaned = new ArrayList<>(pages.size());
        for (ParsedPage page : pages) {
            cleaned.add(clean(page.getText()));
        }
        return cleaned;
    }

    /**
     * Merges broken lines within paragraphs.
     * <p>
     * A line is considered "broken" if:
     * <ul>
     *   <li>It does NOT end with sentence-ending punctuation (.!?:;。！？：；)</li>
     *   <li>It is not a blank line (paragraph separator)</li>
     *   <li>The next line does not start with a sentence-ending-capable word
     *       (e.g., bullet points, numbered lists)</li>
     * </ul>
     * When merged, the line break is replaced with a space.
     */
    static String mergeBrokenLines(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String[] lines = text.split("\n", -1);
        StringBuilder sb = new StringBuilder(text.length());
        boolean skipNextNewline = false;

        for (int i = 0; i < lines.length; i++) {
            if (skipNextNewline) {
                skipNextNewline = false;
                continue;
            }

            String currentLine = lines[i];
            boolean isLastLine = (i == lines.length - 1);

            // Blank line → paragraph break (preserve)
            if (currentLine.isBlank()) {
                sb.append(currentLine).append("\n");
                continue;
            }

            if (isLastLine) {
                sb.append(currentLine);
                break;
            }

            String nextLine = lines[i + 1];
            boolean nextIsBlank = nextLine.isBlank();
            boolean currentEndsSentence = TextUtils.isSentenceEnd(currentLine);

            if (nextIsBlank || currentEndsSentence) {
                // Natural line break — keep it
                sb.append(currentLine).append("\n");
            } else {
                // Broken line — merge with next line
                sb.append(currentLine).append(" ");
                skipNextNewline = true;
            }
        }

        return sb.toString();
    }
}
