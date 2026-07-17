package com.rag.kbmanager.embedding;

import com.rag.kbmanager.embedding.model.EmbeddingRequest;
import com.rag.kbmanager.embedding.model.EmbeddingResponse;

import java.util.List;

/**
 * Strategy interface for computing text embeddings (vector representations).
 * <p>
 * Implementations can be switched via configuration:
 * <pre>
 * embedding.type=mock       # Default — random vectors
 * embedding.type=openai     # OpenAI API
 * embedding.type=dashscope  # Alibaba DashScope
 * embedding.type=bge        # BGE on HuggingFace / local
 * embedding.type=ollama     # Ollama local model
 * embedding.type=huggingface # HuggingFace Inference API
 * </pre>
 */
public interface EmbeddingService {

    /**
     * Computes the embedding vector for a single text.
     */
    EmbeddingResponse embed(EmbeddingRequest request);

    /**
     * Computes embedding vectors for a batch of texts.
     * The default implementation calls {@link #embed(EmbeddingRequest)} for each item.
     */
    List<EmbeddingResponse> embedBatch(List<EmbeddingRequest> requests);

    /**
     * Returns the dimension of the embedding vectors produced by this service.
     */
    int getDimension();
}
