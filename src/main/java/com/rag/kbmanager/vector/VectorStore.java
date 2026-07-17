package com.rag.kbmanager.vector;

import com.rag.kbmanager.vector.model.VectorRecord;

import java.util.List;

/**
 * Interface for vector database operations.
 * <p>
 * Implementations store embedding vectors along with associated metadata
 * (chunkId, documentId, page, chunkIndex, content).
 */
public interface VectorStore {

    /**
     * Initializes the collection / index if it does not already exist.
     * Called once at application startup.
     */
    void initialize();

    /**
     * Inserts a batch of vector records into the store.
     *
     * @param records the records to insert
     */
    void insert(List<VectorRecord> records);

    /**
     * Deletes all records belonging to a given document.
     *
     * @param documentId the document to remove
     */
    void deleteByDocumentId(String documentId);

    /**
     * Returns the total number of vectors currently stored.
     */
    long count();
}
