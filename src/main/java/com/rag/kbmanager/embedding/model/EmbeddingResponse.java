package com.rag.kbmanager.embedding.model;

import java.util.Arrays;

/**
 * Result of embedding computation containing the vector and metadata.
 */
public class EmbeddingResponse {

    private final String text;
    private final float[] vector;
    private final int dimension;
    private final String chunkId;
    private final String documentId;

    public EmbeddingResponse(String text, float[] vector, String chunkId, String documentId) {
        this.text = text;
        this.vector = vector;
        this.dimension = vector != null ? vector.length : 0;
        this.chunkId = chunkId;
        this.documentId = documentId;
    }

    public String getText() { return text; }
    public float[] getVector() { return vector; }
    public int getDimension() { return dimension; }
    public String getChunkId() { return chunkId; }
    public String getDocumentId() { return documentId; }

    @Override
    public String toString() {
        return "EmbeddingResponse{" +
                "dimension=" + dimension +
                ", chunkId='" + chunkId + '\'' +
                ", textPreview='" + (text != null ? text.substring(0, Math.min(50, text.length())) : "") + '\'' +
                '}';
    }
}
