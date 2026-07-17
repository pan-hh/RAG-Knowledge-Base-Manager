package com.rag.kbmanager.controller;

import com.rag.kbmanager.exception.PdfParsingException;
import com.rag.kbmanager.model.Document;
import com.rag.kbmanager.model.IngestionResult;
import com.rag.kbmanager.model.ParseResult;
import com.rag.kbmanager.parser.PdfParser;
import com.rag.kbmanager.service.IngestionPipelineService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    private final PdfParser pdfParser;
    private final IngestionPipelineService ingestionPipeline;
    private final Map<String, Document> documentStore = new ConcurrentHashMap<>();

    public DocumentController(PdfParser pdfParser, IngestionPipelineService ingestionPipeline) {
        this.pdfParser = pdfParser;
        this.ingestionPipeline = ingestionPipeline;
    }

    /**
     * Upload a PDF file and parse its text content.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadDocument(@RequestParam("file") MultipartFile file) {
        log.info("Upload request: fileName={}, size={}", file.getOriginalFilename(), file.getSize());

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase().endsWith(".pdf")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only PDF files are accepted"));
        }

        try {
            String documentId = UUID.randomUUID().toString();
            ParseResult parseResult = pdfParser.parse(documentId, file.getInputStream());

            Document document = new Document(
                    documentId, file.getOriginalFilename(), file.getSize(),
                    parseResult.getPageCount(), MediaType.APPLICATION_PDF_VALUE);
            documentStore.put(documentId, document);

            return ResponseEntity.ok(Map.of(
                    "documentId", documentId,
                    "originalFileName", document.getOriginalFileName(),
                    "pageCount", parseResult.getPageCount(),
                    "fileSize", file.getSize(),
                    "uploadTime", LocalDateTime.now().toString()));

        } catch (PdfParsingException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(Map.of("error", "Failed to parse PDF: " + e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to read file: " + e.getMessage()));
        }
    }

    /**
     * Full ingestion pipeline: upload PDF -> parse -> clean -> chunk -> embed -> Milvus -> ES.
     */
    @PostMapping(value = "/ingest", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> ingestDocument(@RequestParam("file") MultipartFile file) {
        log.info("Ingest request: fileName={}, size={}", file.getOriginalFilename(), file.getSize());

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }

        IngestionResult result = ingestionPipeline.ingest(file);

        if ("FAILED".equals(result.getStatus())) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
        }
        return ResponseEntity.ok(result);
    }

    /**
     * Get document metadata by ID.
     */
    @GetMapping("/{documentId}")
    public ResponseEntity<?> getDocument(@PathVariable String documentId) {
        Document document = documentStore.get(documentId);
        if (document == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Document not found: " + documentId));
        }
        return ResponseEntity.ok(document);
    }
}
