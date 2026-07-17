package com.rag.kbmanager.embedding.impl;

import com.rag.kbmanager.embedding.EmbeddingService;
import com.rag.kbmanager.embedding.model.EmbeddingRequest;
import com.rag.kbmanager.embedding.model.EmbeddingResponse;
import com.rag.kbmanager.exception.EmbeddingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mock embedding service for development and testing.
 * <p>
 * Returns deterministic random vectors based on text hash.
 * Active when {@code embedding.type=mock} (the default).
 */
@Component
@ConditionalOnProperty(name = "embedding.type", havingValue = "mock", matchIfMissing = true)
public class MockEmbeddingService implements EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(MockEmbeddingService.class);

    private final int dimension;

    public MockEmbeddingService(@Value("${embedding.dimension:128}") int dimension) {
        this.dimension = dimension;
        log.info("MockEmbeddingService initialized: dimension={}", dimension);
    }

    @Override
    public EmbeddingResponse embed(EmbeddingRequest request) {
        if (request == null || request.getText() == null || request.getText().isBlank()) {
            throw new EmbeddingException("Cannot embed empty text");
        }

        float[] vector = generateVector(request.getText());
        log.debug("Embedded: text='{}' -> vector[{}]", 
                request.getText().substring(0, Math.min(30, request.getText().length())), 
                dimension);

        return new EmbeddingResponse(
                request.getText(),
                vector,
                request.getChunkId(),
                request.getDocumentId()
        );
    }

    @Override
    public List<EmbeddingResponse> embedBatch(List<EmbeddingRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<EmbeddingResponse> responses = new ArrayList<>(requests.size());
        for (EmbeddingRequest request : requests) {
            responses.add(embed(request));
        }

        log.debug("Batch embedded: {} texts", requests.size());
        return responses;
    }

    @Override
    public int getDimension() {
        return dimension;
    }

    /**
     * Generates a deterministic vector based on the text's hash code.
     * This ensures the same text always produces the same vector (useful for testing).
     * Values are normalized to the range [-1.0, 1.0].
     */
    private float[] generateVector(String text) {
        float[] vector = new float[dimension];
        Random rng = new Random(text.hashCode());
        for (int i = 0; i < dimension; i++) {
            vector[i] = (rng.nextFloat() - 0.5f) * 2.0f;
        }
        return vector;
    }
}
