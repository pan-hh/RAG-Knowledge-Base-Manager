package com.rag.kbmanager.embedding.model;

/**
 * Request for embedding computation.
 */
public class EmbeddingRequest {

    private final String text;
    private final String chunkId;
    private final String documentId;

    public EmbeddingRequest(String text, String chunkId, String documentId) {
        this.text = text;
        this.chunkId = chunkId;
        this.documentId = documentId;
    }

    public EmbeddingRequest(String text) {
        this(text, null, null);
    }

    public String getText() { return text; }
    public String getChunkId() { return chunkId; }
    public String getDocumentId() { return documentId; }
}
