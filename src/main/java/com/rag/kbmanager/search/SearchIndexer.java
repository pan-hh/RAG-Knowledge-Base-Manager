package com.rag.kbmanager.search;

import com.rag.kbmanager.chunk.model.Chunk;

import java.util.List;

public interface SearchIndexer {

    void initialize();

    void indexChunks(List<Chunk> chunks);

    void deleteByDocumentId(String documentId);

    long count();
}
