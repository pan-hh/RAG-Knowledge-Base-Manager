package com.rag.kbmanager.chunk.impl;

import com.rag.kbmanager.chunk.ChunkSplitter;
import com.rag.kbmanager.chunk.model.Chunk;
import com.rag.kbmanager.exception.ChunkingException;
import com.rag.kbmanager.model.ParsedPage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Splits text into fixed-size chunks with configurable overlap.
 * <p>
 * Each chunk has at most {@code chunkSize} characters.
 * Consecutive chunks overlap by {@code overlap} characters.
 * If {@code overlap >= chunkSize}, it is clamped to {@code chunkSize - 1}.
 * The overlap is calculated at the character level.
 */
@Component
public class OverlapChunkSplitter implements ChunkSplitter {

    private static final Logger log = LoggerFactory.getLogger(OverlapChunkSplitter.class);

    @Override
    public String getStrategyName() {
        return "overlap";
    }

    @Override
    public List<Chunk> split(String documentId, String text, int chunkSize, int overlap) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        if (chunkSize < 1) {
            throw new ChunkingException("chunkSize must be >= 1");
        }
        if (overlap < 0) {
            overlap = 0;
        }
        // Clamp overlap to prevent infinite loop
        int effectiveOverlap = Math.min(overlap, chunkSize - 1);

        log.debug("Overlap splitting: doc={}, textLen={}, chunkSize={}, overlap={}",
                documentId, text.length(), chunkSize, effectiveOverlap);

        return doSplit(documentId, text, chunkSize, effectiveOverlap);
    }

    @Override
    public List<Chunk> splitPages(String documentId, List<ParsedPage> pages, int chunkSize, int overlap) {
        if (pages == null || pages.isEmpty()) {
            return List.of();
        }
        if (chunkSize < 1) {
            throw new ChunkingException("chunkSize must be >= 1");
        }

        int effectiveOverlap = Math.min(Math.max(overlap, 0), chunkSize - 1);

        // Build flat text with page offset tracking
        StringBuilder fullText = new StringBuilder();
        List<Integer> pageOffsets = new ArrayList<>();

        for (ParsedPage page : pages) {
            pageOffsets.add(fullText.length());
            if (!page.isBlank()) {
                if (fullText.length() > 0) {
                    fullText.append("\n\n");
                }
                fullText.append(page.getText());
            }
        }

        if (fullText.isEmpty()) {
            return List.of();
        }
        pageOffsets.add(fullText.length());

        String text = fullText.toString();
        List<Chunk> rawChunks = doSplit(documentId, text, chunkSize, effectiveOverlap);

        // Map to pages
        List<Chunk> result = new ArrayList<>(rawChunks.size());
        for (Chunk chunk : rawChunks) {
            int estimatedOffset = chunk.getChunkIndex() * (chunkSize - effectiveOverlap);
            int page = findPage(estimatedOffset, pageOffsets);
            result.add(new Chunk(
                    chunk.getChunkId(),
                    chunk.getDocumentId(),
                    chunk.getContent(),
                    page,
                    chunk.getChunkIndex()
            ));
        }

        log.debug("Overlap page-aware split: doc={}, pages={}, chunks={}",
                documentId, pages.size(), result.size());
        return result;
    }

    /**
     * Core overlap splitting: slides a window of chunkSize with overlap chars shared.
     */
    protected List<Chunk> doSplit(String documentId, String text, int chunkSize, int overlap) {
        List<Chunk> chunks = new ArrayList<>();
        int step = chunkSize - overlap;
        int start = 0;
        int index = 0;

        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            String content = text.substring(start, end);
            chunks.add(new Chunk(
                    UUID.randomUUID().toString(),
                    documentId,
                    content.trim(),
                    0,
                    index
            ));

            // If the last chunk covers the rest of the text, stop
            if (end >= text.length()) {
                break;
            }

            start += step;
            index++;
        }

        return chunks;
    }

    private int findPage(int offset, List<Integer> pageOffsets) {
        for (int i = 0; i < pageOffsets.size() - 1; i++) {
            if (offset >= pageOffsets.get(i) && offset < pageOffsets.get(i + 1)) {
                return i + 1;
            }
        }
        return pageOffsets.size() - 1;
    }
}
