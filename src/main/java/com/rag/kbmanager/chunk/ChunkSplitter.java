package com.rag.kbmanager.chunk;

import com.rag.kbmanager.chunk.model.Chunk;
import com.rag.kbmanager.model.ParsedPage;

import java.util.List;

/**
 * Strategy interface for splitting text into chunks.
 * <p>
 * All implementations must be thread-safe.
 * Implementations are discovered via Spring {@link org.springframework.stereotype.Component}.
 * <p>
 * To add a new strategy:
 * <ol>
 *   <li>Implement this interface</li>
 *   <li>Annotate with {@link org.springframework.stereotype.Component}</li>
 *   <li>Register the strategy key in the configuration ({@code chunk.strategy})</li>
 * </ol>
 */
public interface ChunkSplitter {

    /**
     * Returns the strategy name used in configuration.
     * For example: {@code "fixed"}, {@code "overlap"}, {@code "markdown"}, etc.
     */
    String getStrategyName();

    /**
     * Splits a plain text string into chunks.
     *
     * @param documentId the owning document ID
     * @param text       the full text to split
     * @param chunkSize  maximum characters per chunk
     * @param overlap    number of overlapping characters between consecutive chunks
     * @return list of chunks in document order
     */
    List<Chunk> split(String documentId, String text, int chunkSize, int overlap);

    /**
     * Splits a list of parsed pages into chunks, preserving page metadata.
     *
     * @param documentId the owning document ID
     * @param pages      the parsed pages in order
     * @param chunkSize  maximum characters per chunk
     * @param overlap    number of overlapping characters between consecutive chunks
     * @return list of chunks in document order
     */
    List<Chunk> splitPages(String documentId, List<ParsedPage> pages, int chunkSize, int overlap);
}
