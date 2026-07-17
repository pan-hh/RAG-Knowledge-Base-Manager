package com.rag.kbmanager.model;

import java.time.LocalDateTime;

/**
 * Represents an uploaded document's metadata.
 */
public class Document {

    private String documentId;
    private String originalFileName;
    private long fileSize;
    private int pageCount;
    private String contentType;
    private LocalDateTime uploadTime;

    public Document() {}

    public Document(String documentId, String originalFileName, long fileSize, int pageCount, String contentType) {
        this.documentId = documentId;
        this.originalFileName = originalFileName;
        this.fileSize = fileSize;
        this.pageCount = pageCount;
        this.contentType = contentType;
        this.uploadTime = LocalDateTime.now();
    }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public LocalDateTime getUploadTime() { return uploadTime; }
    public void setUploadTime(LocalDateTime uploadTime) { this.uploadTime = uploadTime; }
}
