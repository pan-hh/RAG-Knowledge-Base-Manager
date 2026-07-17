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
 * Splits text into fixed-size chunks with no overlap.
 * <p>
 * Each chunk has exactly {@code chunkSize} characters, except the last
 * which may be shorter. Chunks are split at character boundaries.
 */
@Component
public class FixedChunkSplitter implements ChunkSplitter {

    private static final Logger log = LoggerFactory.getLogger(FixedChunkSplitter.class);

    @Override
    public String getStrategyName() {
        return "fixed";
    }

    @Override
    public List<Chunk> split(String documentId, String text, int chunkSize, int overlap) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        if (chunkSize < 1) {
            throw new ChunkingException("chunkSize must be >= 1");
        }

        log.debug("Fixed splitting: doc={}, textLen={}, chunkSize={}", documentId, text.length(), chunkSize);
        return doSplit(documentId, text, chunkSize, 0);
    }

    @Override
    public List<Chunk> splitPages(String documentId, List<ParsedPage> pages, int chunkSize, int overlap) {
        if (pages == null || pages.isEmpty()) {
            return List.of();
        }
        if (chunkSize < 1) {
            throw new ChunkingException("chunkSize must be >= 1");
        }

        // Build a flat text with page offset tracking
        StringBuilder fullText = new StringBuilder();
        List<Integer> pageOffsets = new ArrayList<>(); // character offset at start of each page

        for (ParsedPage page : pages) {
            pageOffsets.add(fullText.length());
            if (!page.isBlank()) {
                if (fullText.length() > 0) {
                    fullText.append("\n\n");
                }
                fullText.append(page.getText());
            }
        }

        // If the full text ended up blank, return empty
        if (fullText.isEmpty()) {
            return List.of();
        }

        // Add sentinel offset for last page boundary
        pageOffsets.add(fullText.length());

        String text = fullText.toString();
        List<Chunk> rawChunks = doSplit(documentId, text, chunkSize, 0);

        // Map each chunk to its source page
        List<Chunk> result = new ArrayList<>(rawChunks.size());
        for (Chunk chunk : rawChunks) {
            // Find the page whose offset is closest to but not beyond this chunk's position
            int estimatedOffset = chunk.getChunkIndex() * chunkSize;
            int page = findPage(estimatedOffset, pageOffsets);
            result.add(new Chunk(
                    chunk.getChunkId(),
                    chunk.getDocumentId(),
                    chunk.getContent(),
                    page,
                    chunk.getChunkIndex()
            ));
        }

        log.debug("Fixed page-aware split: doc={}, pages={}, chunks={}", documentId, pages.size(), result.size());
        return result;
    }

    /**
     * Core fixed-size splitting: divides text into chunks of at most chunkSize chars.
     */
    protected List<Chunk> doSplit(String documentId, String text, int chunkSize, int overlap) {
        List<Chunk> chunks = new ArrayList<>();
        int start = 0;
        int index = 0;

        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            String content = text.substring(start, end);
            chunks.add(new Chunk(
                    UUID.randomUUID().toString(),
                    documentId,
                    content.trim(),
                    0,   // page unknown in plain-text mode
                    index
            ));
            start = end;
            index++;
        }

        return chunks;
    }

    /**
     * Finds the page number (1-based) for a given character offset.
     */
    private int findPage(int offset, List<Integer> pageOffsets) {
        for (int i = 0; i < pageOffsets.size() - 1; i++) {
            if (offset >= pageOffsets.get(i) && offset < pageOffsets.get(i + 1)) {
                return i + 1; // 1-based page number
            }
        }
        return pageOffsets.size() - 1; // last page
    }
}
