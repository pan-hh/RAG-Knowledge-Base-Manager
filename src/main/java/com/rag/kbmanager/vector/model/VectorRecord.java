package com.rag.kbmanager.vector.model;

/**
 * A single vector record combining an embedding vector with its metadata.
 * This is the unit of storage in the vector database.
 */
public class VectorRecord {

    private final String chunkId;
    private final String documentId;
    private final int page;
    private final int chunkIndex;
    private final String content;
    private final float[] vector;

    public VectorRecord(String chunkId, String documentId, int page, int chunkIndex,
                        String content, float[] vector) {
        this.chunkId = chunkId;
        this.documentId = documentId;
        this.page = page;
        this.chunkIndex = chunkIndex;
        this.content = content;
        this.vector = vector;
    }

    public String getChunkId() { return chunkId; }
    public String getDocumentId() { return documentId; }
    public int getPage() { return page; }
    public int getChunkIndex() { return chunkIndex; }
    public String getContent() { return content; }
    public float[] getVector() { return vector; }
}
