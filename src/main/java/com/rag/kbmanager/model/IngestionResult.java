package com.rag.kbmanager.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class IngestionResult {

    private final String documentId;
    private final int pageCount;
    private final int chunkCount;
    private final String status;
    private final long totalProcessingTimeMs;
    private final Map<String, Object> details;

    private IngestionResult(Builder builder) {
        this.documentId = builder.documentId;
        this.pageCount = builder.pageCount;
        this.chunkCount = builder.chunkCount;
        this.status = builder.status;
        this.totalProcessingTimeMs = builder.totalProcessingTimeMs;
        this.details = builder.details;
    }

    public String getDocumentId() { return documentId; }
    public int getPageCount() { return pageCount; }
    public int getChunkCount() { return chunkCount; }
    public String getStatus() { return status; }
    public long getTotalProcessingTimeMs() { return totalProcessingTimeMs; }
    public Map<String, Object> getDetails() { return details; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String documentId;
        private int pageCount;
        private int chunkCount;
        private String status = "SUCCESS";
        private long totalProcessingTimeMs;
        private final Map<String, Object> details = new LinkedHashMap<>();

        public Builder documentId(String val) { this.documentId = val; return this; }
        public Builder pageCount(int val) { this.pageCount = val; return this; }
        public Builder chunkCount(int val) { this.chunkCount = val; return this; }
        public Builder status(String val) { this.status = val; return this; }
        public Builder totalProcessingTimeMs(long val) { this.totalProcessingTimeMs = val; return this; }
        public Builder detail(String key, Object val) { this.details.put(key, val); return this; }

        public IngestionResult build() { return new IngestionResult(this); }
    }
}
