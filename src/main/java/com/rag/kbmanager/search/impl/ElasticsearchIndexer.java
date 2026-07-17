package com.rag.kbmanager.search.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.mapping.Property;
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import co.elastic.clients.elasticsearch.indices.IndexSettings;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.CountRequest;
import co.elastic.clients.elasticsearch.core.DeleteByQueryRequest;
import co.elastic.clients.elasticsearch.core.CountResponse;
import co.elastic.clients.elasticsearch.core.DeleteByQueryResponse;
import com.rag.kbmanager.chunk.model.Chunk;
import com.rag.kbmanager.exception.SearchIndexException;
import com.rag.kbmanager.search.SearchIndexer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ElasticsearchIndexer implements SearchIndexer {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchIndexer.class);

    private final ElasticsearchClient client;
    private final String indexName;

    public ElasticsearchIndexer(
            ElasticsearchClient client,
            @Value("${elasticsearch.index.name:knowledge_chunks}") String indexName) {
        this.client = client;
        this.indexName = indexName;
    }

    @Override
    public void initialize() {
        try {
            boolean exists = client.indices().exists(ExistsRequest.of(e -> e.index(indexName))).value();

            if (exists) {
                log.info("Index '{}' already exists", indexName);
                return;
            }

            log.info("Creating index '{}'", indexName);

            TypeMapping mapping = TypeMapping.of(m -> m
                .properties("chunkId", Property.of(p -> p.keyword(k -> k)))
                .properties("documentId", Property.of(p -> p.keyword(k -> k)))
                .properties("page", Property.of(p -> p.integer(k -> k)))
                .properties("chunkIndex", Property.of(p -> p.integer(k -> k)))
                .properties("content", Property.of(p -> p.text(t -> t.analyzer("standard"))))
            );

            client.indices().create(c -> c
                .index(indexName)
                .mappings(mapping)
                .settings(IndexSettings.of(s -> s.numberOfShards("1").numberOfReplicas("0")))
            );

            log.info("Index '{}' created successfully", indexName);

        } catch (IOException e) {
            log.error("Failed to initialize Elasticsearch index", e);
            throw new SearchIndexException("Failed to initialize ES index: " + e.getMessage(), e);
        }
    }

    @Override
    public void indexChunks(List<Chunk> chunks) {
        if (chunks == null || chunks.isEmpty()) return;

        try {
            for (Chunk chunk : chunks) {
                Map<String, Object> doc = new HashMap<>();
                doc.put("chunkId", chunk.getChunkId());
                doc.put("documentId", chunk.getDocumentId());
                doc.put("page", chunk.getPage());
                doc.put("chunkIndex", chunk.getChunkIndex());
                doc.put("content", chunk.getContent());

                client.index(IndexRequest.of(i -> i
                    .index(indexName)
                    .id(chunk.getChunkId())
                    .document(doc)
                ));
            }
            log.info("Indexed {} chunks into '{}'", chunks.size(), indexName);

        } catch (IOException e) {
            log.error("Failed to index chunks", e);
            throw new SearchIndexException("Failed to index chunks: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteByDocumentId(String documentId) {
        try {
            DeleteByQueryResponse response = client.deleteByQuery(DeleteByQueryRequest.of(d -> d
                .index(List.of(indexName))
                .query(q -> q
                    .term(t -> t.field("documentId").value(v -> v.stringValue(documentId)))
                )
                .refresh(true)
            ));
            log.info("Deleted {} documents for '{}' from ES", response.deleted(), documentId);

        } catch (IOException e) {
            log.error("Failed to delete documents for '{}' from ES", documentId, e);
            throw new SearchIndexException("Failed to delete from ES: " + e.getMessage(), e);
        }
    }

    @Override
    public long count() {
        try {
            CountResponse response = client.count(CountRequest.of(c -> c.index(List.of(indexName))));
            return response.count();
        } catch (IOException e) {
            log.error("Failed to count ES documents", e);
            throw new SearchIndexException("Failed to count ES documents: " + e.getMessage(), e);
        }
    }
}
