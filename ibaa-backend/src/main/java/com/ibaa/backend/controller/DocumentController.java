package com.ibaa.backend.controller;

import com.ibaa.backend.dto.response.DocumentResponse;
import com.ibaa.backend.entity.Document;
import com.ibaa.backend.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping
    public List<DocumentResponse> getAllDocuments() {
        return documentService.getAllDocuments();
    }

    @PostMapping("/upload")
    public DocumentResponse uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "sourceModule", defaultValue = "GENERAL") String sourceModule,
            @RequestParam(value = "documentType", defaultValue = "DOCUMENT") String documentType
    ) {
        return documentService.uploadDocument(file, sourceModule, documentType);
    }

    @GetMapping("/{documentId}/file")
    public ResponseEntity<Resource> getDocumentFile(@PathVariable Long documentId) {
        try {
            Document document = documentService.getDocumentEntityById(documentId);

            Path filePath = documentService.resolveDocumentPath(document);
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new RuntimeException(
                        "Dosya okunamadı: " + document.getFileName()
                );
}
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + document.getFileName() + "\"")
                    .body(resource);

        } catch (Exception e) {
            throw new RuntimeException("Dosya açılırken hata oluştu: " + e.getMessage(), e);
        }
    }

@DeleteMapping("/{documentId}")
public ResponseEntity<Void> deleteDocument(
        @PathVariable Long documentId
) {
    documentService.deleteDocument(documentId);
    return ResponseEntity.noContent().build();
}
}