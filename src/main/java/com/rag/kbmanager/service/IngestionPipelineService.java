package com.rag.kbmanager.service;

import com.rag.kbmanager.chunk.ChunkSplitter;
import com.rag.kbmanager.chunk.model.Chunk;
import com.rag.kbmanager.cleaner.TextCleaner;
import com.rag.kbmanager.embedding.EmbeddingService;
import com.rag.kbmanager.embedding.model.EmbeddingRequest;
import com.rag.kbmanager.embedding.model.EmbeddingResponse;
import com.rag.kbmanager.model.IngestionResult;
import com.rag.kbmanager.model.ParseResult;
import com.rag.kbmanager.parser.PdfParser;
import com.rag.kbmanager.search.SearchIndexer;
import com.rag.kbmanager.vector.VectorStore;
import com.rag.kbmanager.vector.model.VectorRecord;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class IngestionPipelineService {

    private static final Logger log = LoggerFactory.getLogger(IngestionPipelineService.class);

    private final PdfParser pdfParser;
    private final TextCleaner textCleaner;
    private final List<ChunkSplitter> chunkSplitters;
    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;
    private final SearchIndexer searchIndexer;

    @Value("${chunk.strategy:overlap}")
    private String chunkStrategy;

    @Value("${chunk.size:512}")
    private int chunkSize;

    @Value("${chunk.overlap:128}")
    private int chunkOverlap;

    public IngestionPipelineService(
            PdfParser pdfParser,
            TextCleaner textCleaner,
            List<ChunkSplitter> chunkSplitters,
            EmbeddingService embeddingService,
            VectorStore vectorStore,
            SearchIndexer searchIndexer) {
        this.pdfParser = pdfParser;
        this.textCleaner = textCleaner;
        this.chunkSplitters = chunkSplitters;
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
        this.searchIndexer = searchIndexer;
    }

    @PostConstruct
    public void initStores() {
        log.info("Initializing vector store and search index...");
        vectorStore.initialize();
        searchIndexer.initialize();
        log.info("Storage initialization complete");
    }

    public IngestionResult ingest(MultipartFile file) {
        long start = System.currentTimeMillis();
        String documentId = UUID.randomUUID().toString();
        IngestionResult.Builder result = IngestionResult.builder()
                .documentId(documentId)
                .status("SUCCESS");

        try {
            // ===== Step 1: Parse PDF =====
            log.info("[1/6] Parsing PDF: documentId={}", documentId);
            long t1 = System.currentTimeMillis();
            ParseResult parseResult;
            try (InputStream is = file.getInputStream()) {
                parseResult = pdfParser.parse(documentId, is);
            }
            result.pageCount(parseResult.getPageCount());
            result.detail("parseTimeMs", System.currentTimeMillis() - t1);
            log.info("  Parsed {} pages ({} total chars)", parseResult.getPageCount(), parseResult.getFullText().length());

            // ===== Step 2: Clean Text =====
            log.info("[2/6] Cleaning text...");
            long t2 = System.currentTimeMillis();
            List<String> cleanedPages = textCleaner.cleanPages(parseResult.getPages());
            result.detail("cleanTimeMs", System.currentTimeMillis() - t2);

            // ===== Step 3: Chunk Split =====
            log.info("[3/6] Splitting chunks (strategy={}, size={}, overlap={})",
                    chunkStrategy, chunkSize, chunkOverlap);
            long t3 = System.currentTimeMillis();
            ChunkSplitter splitter = resolveChunkSplitter();
            List<Chunk> chunks = splitter.splitPages(documentId, parseResult.getPages(), chunkSize, chunkOverlap);
            result.chunkCount(chunks.size());
            result.detail("chunkTimeMs", System.currentTimeMillis() - t3);
            log.info("  Created {} chunks", chunks.size());

            // ===== Step 4: Embedding =====
            log.info("[4/6] Computing embeddings (dim={})...", embeddingService.getDimension());
            long t4 = System.currentTimeMillis();
            List<EmbeddingRequest> embedRequests = chunks.stream()
                    .map(c -> new EmbeddingRequest(c.getContent(), c.getChunkId(), c.getDocumentId()))
                    .toList();
            List<EmbeddingResponse> embeddings = embeddingService.embedBatch(embedRequests);
            result.detail("embedTimeMs", System.currentTimeMillis() - t4);
            log.info("  Computed {} embeddings", embeddings.size());

            // ===== Step 5: Build Vector Records =====
            List<VectorRecord> records = new ArrayList<>(chunks.size());
            for (int i = 0; i < chunks.size(); i++) {
                Chunk c = chunks.get(i);
                records.add(new VectorRecord(
                        c.getChunkId(), c.getDocumentId(), c.getPage(), c.getChunkIndex(),
                        c.getContent(), embeddings.get(i).getVector()));
            }

            // ===== Step 6: Store in Milvus + ES =====
            log.info("[5/6] Storing {} vectors in Milvus...", records.size());
            long t5 = System.currentTimeMillis();
            vectorStore.insert(records);
            result.detail("milvusTimeMs", System.currentTimeMillis() - t5);

            log.info("[6/6] Indexing {} chunks in Elasticsearch...", chunks.size());
            long t6 = System.currentTimeMillis();
            searchIndexer.indexChunks(chunks);
            result.detail("esTimeMs", System.currentTimeMillis() - t6);

            // ===== Complete =====
            long total = System.currentTimeMillis() - start;
            result.totalProcessingTimeMs(total);
            log.info("Ingestion complete: documentId={}, chunks={}, totalTime={}ms",
                    documentId, chunks.size(), total);

        } catch (Exception e) {
            long total = System.currentTimeMillis() - start;
            result.status("FAILED").totalProcessingTimeMs(total);
            result.detail("error", e.getClass().getSimpleName() + ": " + e.getMessage());
            log.error("Ingestion failed: documentId={}, error={}", documentId, e.getMessage(), e);
        }

        return result.build();
    }

    private ChunkSplitter resolveChunkSplitter() {
        return chunkSplitters.stream()
                .filter(s -> s.getStrategyName().equals(chunkStrategy))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown chunk strategy: '" + chunkStrategy + "'. Available: "
                                + chunkSplitters.stream().map(ChunkSplitter::getStrategyName).toList()));
    }
}
