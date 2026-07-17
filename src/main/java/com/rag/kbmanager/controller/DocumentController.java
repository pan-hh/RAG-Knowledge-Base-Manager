package com.rag.kbmanager.controller;

import com.rag.kbmanager.exception.PdfParsingException;
import com.rag.kbmanager.model.Document;
import com.rag.kbmanager.model.ParseResult;
import com.rag.kbmanager.parser.PdfParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * REST controller for document upload and parsing operations.
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    private final PdfParser pdfParser;
    // In-memory document store (for this demo; replace with DB in production)
    private final Map<String, Document> documentStore = new ConcurrentHashMap<>();

    public DocumentController(PdfParser pdfParser) {
        this.pdfParser = pdfParser;
    }

    /**
     * Upload a PDF file and parse its text content.
     * Returns document metadata including the generated document ID and page count.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadDocument(@RequestParam("file") MultipartFile file) {
        log.info("Upload request received: fileName={}, size={}", file.getOriginalFilename(), file.getSize());

        // Validate
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.equals(MediaType.APPLICATION_PDF_VALUE)) {
            // Also allow files with .pdf extension even if content type is wrong
            String originalName = file.getOriginalFilename();
            if (originalName == null || !originalName.toLowerCase().endsWith(".pdf")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Only PDF files are accepted"));
            }
        }

        try {
            // Generate a unique document ID
            String documentId = UUID.randomUUID().toString();

            // Parse the PDF
            ParseResult parseResult = pdfParser.parse(documentId, file.getInputStream());

            // Create document metadata
            Document document = new Document(
                    documentId,
                    file.getOriginalFilename(),
                    file.getSize(),
                    parseResult.getPageCount(),
                    MediaType.APPLICATION_PDF_VALUE
            );
            documentStore.put(documentId, document);

            log.info("Document uploaded and parsed: documentId={}, pages={}", documentId, parseResult.getPageCount());

            return ResponseEntity.ok(Map.of(
                    "documentId", documentId,
                    "originalFileName", document.getOriginalFileName(),
                    "pageCount", parseResult.getPageCount(),
                    "fileSize", file.getSize(),
                    "uploadTime", LocalDateTime.now().toString()
            ));

        } catch (PdfParsingException e) {
            log.error("PDF parsing failed", e);
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(Map.of("error", "Failed to parse PDF: " + e.getMessage()));
        } catch (IOException e) {
            log.error("Failed to read uploaded file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to read file: " + e.getMessage()));
        }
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
