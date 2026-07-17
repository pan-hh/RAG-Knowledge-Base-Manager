package com.rag.kbmanager.parser.impl;

import com.rag.kbmanager.exception.PdfParsingException;
import com.rag.kbmanager.model.ParseResult;
import com.rag.kbmanager.model.ParsedPage;
import com.rag.kbmanager.parser.PdfParser;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * PDF parser implementation using Apache PDFBox 3.x.
 * <p>
 * Handles:
 * <ul>
 *   <li>Multi-page PDFs</li>
 *   <li>Blank pages (returns empty text)</li>
 *   <li>Hyphenation across lines (e.g. &quot;exam-\nple&quot; &rarr; &quot;example&quot;)</li>
 *   <li>Excessive whitespace normalization</li>
 * </ul>
 */
@Component
public class PdfBoxParser implements PdfParser {

    private static final Logger log = LoggerFactory.getLogger(PdfBoxParser.class);

    @Override
    public ParseResult parse(String documentId, InputStream inputStream) {
        log.debug("Parsing PDF: documentId={}", documentId);

        try (PDDocument document = Loader.loadPDF(inputStream.readAllBytes())) {
            int totalPages = document.getNumberOfPages();
            log.debug("PDF loaded: documentId={}, pages={}", documentId, totalPages);

            List<ParsedPage> pages = new ArrayList<>(totalPages);

            for (int pageNum = 1; pageNum <= totalPages; pageNum++) {
                String rawText = extractTextFromPage(document, pageNum);
                String cleanedText = cleanExtractedText(rawText);
                pages.add(new ParsedPage(pageNum, cleanedText));

                log.debug("Page {} extracted: {} chars", pageNum, cleanedText.length());
            }

            return new ParseResult(documentId, totalPages, pages);

        } catch (IOException e) {
            log.error("Failed to parse PDF: documentId={}", documentId, e);
            throw new PdfParsingException("Failed to parse PDF: " + e.getMessage(), e);
        }
    }

    /**
     * Extracts text from a specific page using PDFTextStripper.
     * PDFBox uses 1-based page numbering.
     */
    private String extractTextFromPage(PDDocument document, int pageNum) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(pageNum);
        stripper.setEndPage(pageNum);
        stripper.setSortByPosition(true);
        // Preserve paragraph breaks but avoid excessive line breaks
        stripper.setLineSeparator("\n");
        stripper.setParagraphStart("\n\n");
        stripper.setSortByPosition(true);

        return stripper.getText(document);
    }

    /**
     * Post-processes raw PDFBox text to handle common issues:
     * <ul>
     *   <li>Join hyphenated words split across lines (e.g. &quot;exam-\nple&quot;)</li>
     *   <li>Replace consecutive spaces with a single space</li>
     *   <li>Strip non-printable control characters (except \n, \r, \t)</li>
     *   <li>Trim leading/trailing whitespace per page</li>
     * </ul>
     */
    private String cleanExtractedText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        // Step 1: Handle hyphenation — join words split across line breaks
        // Pattern: letter + hyphen + optional whitespace + newline + letter
        String result = text.replaceAll("(?<=\\p{L})-\\s*\\n(?=\\p{L})", "");

        // Step 2: Remove control characters except \n, \r, \t
        result = result.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "");

        // Step 3: Normalize whitespace — replace multiple spaces/tabs with single space
        result = result.replaceAll("[ \\t]+", " ");

        // Step 4: Normalize multiple blank lines to at most two
        result = result.replaceAll("\\n{3,}", "\n\n");

        // Step 5: Trim
        result = result.trim();

        return result;
    }
}
