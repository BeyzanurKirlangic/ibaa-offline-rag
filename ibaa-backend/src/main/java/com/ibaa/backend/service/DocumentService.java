package com.ibaa.backend.service;

import com.ibaa.backend.dto.response.DocumentResponse;
import com.ibaa.backend.entity.Document;
import com.ibaa.backend.entity.DocumentStatus;
import com.ibaa.backend.job.DocumentProcessingWorker;
import com.ibaa.backend.job.Job;
import com.ibaa.backend.job.JobQueueService;
import com.ibaa.backend.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;
import com.ibaa.backend.rag.embedding.VectorStoreService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final JobQueueService jobQueueService;
    private final DocumentProcessingWorker documentProcessingWorker;
    private final VectorStoreService vectorStoreService;

    @Value("${ibaa.upload-dir:./data/documents}")
    private String uploadDir;

    public List<DocumentResponse> getAllDocuments() {
        return documentRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public DocumentResponse uploadDocument(MultipartFile file, String sourceModule, String documentType) {
        try {
            validateFile(file);

            String fileName = file.getOriginalFilename();

            if (fileName == null || fileName.isBlank()) {
                throw new RuntimeException("Dosya adı geçersiz");
            }

            String extension = getFileExtension(fileName).toLowerCase();
            String storedFileName = UUID.randomUUID() + extension;

            Path uploadPath = Path.of(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            Path targetPath = uploadPath.resolve(storedFileName);
            file.transferTo(targetPath.toFile());

            Document document = Document.builder()
                    .fileName(fileName)
                    .storedFileName(storedFileName)
                    .filePath(targetPath.toString())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .documentType(documentType)
                    .sourceModule(sourceModule)
                    .status(DocumentStatus.UPLOADED)
                    .chunkCount(0)
                    .uploadedAt(LocalDateTime.now())
                    .processedAt(null)
                    .build();

            Document savedDocument = documentRepository.save(document);

            Job job = jobQueueService.createDocumentProcessingJob(savedDocument.getId());
            documentProcessingWorker.startProcessing(job.getId(), savedDocument.getId());

            return mapToResponse(savedDocument);

        } catch (Exception e) {
            throw new RuntimeException("Belge yüklenirken hata oluştu: " + e.getMessage(), e);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null) {
            throw new RuntimeException("Dosya bulunamadı");
        }

        if (file.isEmpty()) {
            throw new RuntimeException("Dosya boş olamaz");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new RuntimeException("Dosya adı geçersiz");
        }

        String extension = getFileExtension(fileName).toLowerCase();

        if (!extension.equals(".pdf") && !extension.equals(".txt")) {
            throw new RuntimeException("Sadece PDF ve TXT dosyaları desteklenir");
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }

        return fileName.substring(fileName.lastIndexOf("."));
    }

    public Document getDocumentEntityById(Long documentId) {
    return documentRepository.findById(documentId)
            .orElseThrow(() -> new RuntimeException("Belge bulunamadı: " + documentId));
            
}


public Path resolveDocumentPath(Document document) {
    if (document == null) {
        throw new RuntimeException("Belge bilgisi bulunamadı.");
    }

    String storedFileName = document.getStoredFileName();

    if (storedFileName != null && !storedFileName.isBlank()) {
        Path currentUploadPath = Path.of(uploadDir)
                .toAbsolutePath()
                .normalize()
                .resolve(storedFileName)
                .normalize();

        if (Files.exists(currentUploadPath)) {
            return currentUploadPath;
        }
    }

    String savedFilePath = document.getFilePath();

    if (savedFilePath != null && !savedFilePath.isBlank()) {
        Path legacyPath = Path.of(savedFilePath)
                .toAbsolutePath()
                .normalize();

        if (Files.exists(legacyPath)) {
            return legacyPath;
        }
    }

    throw new RuntimeException(
            "Dosya bulunamadı: " + document.getFileName()
    );
}
    @Transactional
public void deleteDocument(Long documentId) {
    Document document = getDocumentEntityById(documentId);

    Path filePath = null;

    try {
        filePath = resolveDocumentPath(document);
    } catch (RuntimeException ignored) {
        // Fiziksel dosya daha önce kaldırılmış olsa bile
        // veritabanı ve vektör kayıtları silinebilsin.
    }

    try {
        /*
         * Önce RAG kayıtlarını temizliyoruz.
         * Böylece silinen belge artık cevaplarda kaynak olarak dönmez.
         */
        vectorStoreService.removeDocumentSegments(documentId);

        /*
         * Daha sonra veritabanındaki belge kaydını siliyoruz.
         */
        documentRepository.delete(document);
        documentRepository.flush();

        /*
         * Son olarak fiziksel dosyayı siliyoruz.
         */
        if (filePath != null) {
            Files.deleteIfExists(filePath);
        }

    } catch (Exception e) {
        throw new RuntimeException(
                "Belge silinirken hata oluştu: " + e.getMessage(),
                e
        );
    }
}

    private DocumentResponse mapToResponse(Document document) {
        return DocumentResponse.builder()
                .id(document.getId())
                .fileName(document.getFileName())
                .storedFileName(document.getStoredFileName())
                .documentType(document.getDocumentType())
                .sourceModule(document.getSourceModule())
                .status(document.getStatus().name())
                .chunkCount(document.getChunkCount())
                .fileSize(document.getFileSize())
                .contentType(document.getContentType())
                .uploadedAt(document.getUploadedAt())
                .processedAt(document.getProcessedAt())
                .build();
    }
}