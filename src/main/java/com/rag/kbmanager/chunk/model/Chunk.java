package com.rag.kbmanager.chunk.model;

/**
 * Represents a single chunk of text after splitting.
 * Contains the text content along with metadata for traceability.
 */
public class Chunk {

    private final String chunkId;
    private final String documentId;
    private final String content;
    private final int page;
    private final int chunkIndex;

    public Chunk(String chunkId, String documentId, String content, int page, int chunkIndex) {
        this.chunkId = chunkId;
        this.documentId = documentId;
        this.content = content;
        this.page = page;
        this.chunkIndex = chunkIndex;
    }

    public String getChunkId() { return chunkId; }
    public String getDocumentId() { return documentId; }
    public String getContent() { return content; }
    public int getPage() { return page; }
    public int getChunkIndex() { return chunkIndex; }

    @Override
    public String toString() {
        return "Chunk{" +
                "chunkId='" + chunkId + '\'' +
                ", documentId='" + documentId + '\'' +
                ", page=" + page +
                ", chunkIndex=" + chunkIndex +
                ", contentLength=" + (content != null ? content.length() : 0) +
                '}';
    }
}
