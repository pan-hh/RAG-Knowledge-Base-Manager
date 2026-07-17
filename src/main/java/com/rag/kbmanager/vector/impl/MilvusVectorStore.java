package com.rag.kbmanager.vector.impl;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.rag.kbmanager.exception.VectorStoreException;
import com.rag.kbmanager.vector.VectorStore;
import com.rag.kbmanager.vector.model.VectorRecord;
import io.milvus.v2.client.MilvusClientV2;
import io.milvus.v2.common.DataType;
import io.milvus.v2.common.IndexParam;
import io.milvus.v2.service.collection.request.CreateCollectionReq;
import io.milvus.v2.service.collection.request.HasCollectionReq;
import io.milvus.v2.service.vector.request.InsertReq;
import io.milvus.v2.service.vector.request.QueryReq;
import io.milvus.v2.service.vector.response.QueryResp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Milvus-backed {@link VectorStore} implementation using the V2 API.
 *
 * <p>Collection: {@code knowledge_chunks}
 * Schema:
 * <ul>
 *   <li>chunk_id (VarChar, PK)</li>
 *   <li>document_id (VarChar)</li>
 *   <li>page (Int64)</li>
 *   <li>chunk_index (Int64)</li>
 *   <li>content (VarChar, max 65535)</li>
 *   <li>vector (FloatVector, dim 128)</li>
 * </ul>
 */
@Component
public class MilvusVectorStore implements VectorStore {

    private static final Logger log = LoggerFactory.getLogger(MilvusVectorStore.class);

    private final MilvusClientV2 client;
    private final String collectionName;
    private final int dimension;
    private final Gson gson = new Gson();

    public MilvusVectorStore(
            MilvusClientV2 client,
            @Value("${milvus.collection.name:knowledge_chunks}") String collectionName,
            @Value("${milvus.collection.dimension:128}") int dimension) {
        this.client = client;
        this.collectionName = collectionName;
        this.dimension = dimension;
    }

    @Override
    public void initialize() {
        try {
            boolean exists = client.hasCollection(HasCollectionReq.builder()
                    .collectionName(collectionName)
                    .build());

            if (exists) {
                log.info("Collection '{}' already exists", collectionName);
                return;
            }

            log.info("Creating collection '{}' (dim={})", collectionName, dimension);

            List<CreateCollectionReq.FieldSchema> fields = List.of(
                    field("chunk_id", DataType.VarChar).maxLength(64).isPrimaryKey(true).autoID(false).build(),
                    field("document_id", DataType.VarChar).maxLength(64).build(),
                    field("page", DataType.Int64).build(),
                    field("chunk_index", DataType.Int64).build(),
                    field("content", DataType.VarChar).maxLength(65535).build(),
                    field("vector", DataType.FloatVector).dimension(dimension).build()
            );

            CreateCollectionReq.CollectionSchema schema =
                    CreateCollectionReq.CollectionSchema.builder()
                            .fieldSchemaList(fields)
                            .build();

            Map<String, Object> extraParams = new HashMap<>();
            extraParams.put("nlist", 128);

            IndexParam indexParam = IndexParam.builder()
                    .fieldName("vector")
                    .indexType(IndexParam.IndexType.IVF_FLAT)
                    .metricType(IndexParam.MetricType.COSINE)
                    .extraParams(extraParams)
                    .build();

            CreateCollectionReq req = CreateCollectionReq.builder()
                    .collectionName(collectionName)
                    .collectionSchema(schema)
                    .indexParams(List.of(indexParam))
                    .numShards(1)
                    .build();

            client.createCollection(req);
            log.info("Collection '{}' created successfully", collectionName);

        } catch (Exception e) {
            log.error("Failed to initialize Milvus collection", e);
            throw new VectorStoreException("Failed to initialize Milvus collection: " + e.getMessage(), e);
        }
    }

    @Override
    public void insert(List<VectorRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }

        try {
            List<JsonObject> data = new ArrayList<>(records.size());
            for (VectorRecord record : records) {
                JsonObject row = new JsonObject();
                row.addProperty("chunk_id", record.getChunkId());
                row.addProperty("document_id", record.getDocumentId());
                row.addProperty("page", record.getPage());
                row.addProperty("chunk_index", record.getChunkIndex());
                row.addProperty("content", record.getContent());
                row.add("vector", gson.toJsonTree(record.getVector()));
                data.add(row);
            }

            InsertReq req = InsertReq.builder()
                    .collectionName(collectionName)
                    .data(data)
                    .build();

            var response = client.insert(req);
            log.info("Inserted {} records into '{}' (insertCount={})",
                    records.size(), collectionName, response.getInsertCnt());

        } catch (Exception e) {
            log.error("Failed to insert vectors into Milvus", e);
            throw new VectorStoreException("Failed to insert vectors: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteByDocumentId(String documentId) {
        try {
            QueryResp queryResp = client.query(QueryReq.builder()
                    .collectionName(collectionName)
                    .filter("document_id == \"" + documentId + "\"")
                    .outputFields(List.of("chunk_id"))
                    .build());

            List<String> ids = new ArrayList<>();
            for (QueryResp.QueryResult result : queryResp.getQueryResults()) {
                Object chunkId = result.getEntity().get("chunk_id");
                if (chunkId != null) {
                    ids.add(chunkId.toString());
                }
            }

            if (!ids.isEmpty()) {
                String joined = String.join("\",\"", ids);
                client.delete(io.milvus.v2.service.vector.request.DeleteReq.builder()
                        .collectionName(collectionName)
                        .filter("chunk_id in [\"" + joined + "\"]")
                        .build());
                log.info("Deleted {} records for document '{}'", ids.size(), documentId);
            } else {
                log.info("No records found for document '{}'", documentId);
            }

        } catch (Exception e) {
            log.error("Failed to delete vectors for document '{}'", documentId, e);
            throw new VectorStoreException("Failed to delete vectors: " + e.getMessage(), e);
        }
    }

    @Override
    public long count() {
        try {
            var stats = client.getCollectionStats(
                    io.milvus.v2.service.collection.request.GetCollectionStatsReq.builder()
                            .collectionName(collectionName)
                            .build());
            Long count = stats.getNumOfEntities();
            return count != null ? count : 0L;
        } catch (Exception e) {
            log.error("Failed to count vectors", e);
            throw new VectorStoreException("Failed to count vectors: " + e.getMessage(), e);
        }
    }

    private static CreateCollectionReq.FieldSchema.FieldSchemaBuilder<?, ?> field(String name, DataType type) {
        return CreateCollectionReq.FieldSchema.builder().name(name).dataType(type);
    }
}
