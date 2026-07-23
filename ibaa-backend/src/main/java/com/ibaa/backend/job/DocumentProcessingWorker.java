package com.ibaa.backend.job;

import com.ibaa.backend.ai.OllamaVisionService;
import com.ibaa.backend.document.chunk.SemanticChunkService;
import com.ibaa.backend.document.parser.DocumentParser;
import com.ibaa.backend.document.parser.ParsedPage;
import com.ibaa.backend.document.render.PdfPageRenderingService;
import com.ibaa.backend.entity.Document;
import com.ibaa.backend.entity.DocumentStatus;
import com.ibaa.backend.rag.embedding.VectorStoreService;
import com.ibaa.backend.rag.vision.decision.PageAnalysisDecision;
import com.ibaa.backend.rag.vision.decision.PageAnalysisDecisionService;
import com.ibaa.backend.repository.DocumentRepository;
import dev.langchain4j.data.segment.TextSegment;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
@RequiredArgsConstructor
public class DocumentProcessingWorker {

    private static final Logger log =
            LoggerFactory.getLogger(DocumentProcessingWorker.class);

    private final JobQueueService jobQueueService;
    private final DocumentRepository documentRepository;
    private final DocumentParser documentParser;
    private final SemanticChunkService semanticChunkService;
    private final VectorStoreService vectorStoreService;
    private final PdfPageRenderingService pdfPageRenderingService;
    private final PageAnalysisDecisionService pageAnalysisDecisionService;
    private final OllamaVisionService ollamaVisionService;

    private final ExecutorService executorService =
            Executors.newFixedThreadPool(2);

    public void startProcessing(UUID jobId, Long documentId) {
        executorService.submit(() -> process(jobId, documentId));
    }

    private void process(UUID jobId, Long documentId) {

        try {
            jobQueueService.markRunning(
                    jobId,
                    "Belge işleniyor..."
            );

            Document document = documentRepository.findById(documentId)
                    .orElseThrow(() ->
                            new RuntimeException(
                                    "Belge bulunamadı: " + documentId
                            )
                    );

            document.setStatus(DocumentStatus.PROCESSING);
            documentRepository.save(document);

            jobQueueService.updateProgress(
                    jobId,
                    20,
                    "Dosya okunuyor..."
            );

            List<ParsedPage> pages =
                    documentParser.parse(document);

            if (document.getFileName()
                    .toLowerCase()
                    .endsWith(".pdf")) {

                jobQueueService.updateProgress(
                        jobId,
                        35,
                        "PDF sayfaları görsele dönüştürülüyor..."
                );

                pdfPageRenderingService.render(document);

                jobQueueService.updateProgress(
                        jobId,
                        40,
                        "Sayfaların görsel analiz ihtiyacı belirleniyor..."
                );

                analyzePages(pages);
            }

            jobQueueService.updateProgress(
                    jobId,
                    45,
                    "Anlamlı metin parçaları hazırlanıyor..."
            );

            List<TextSegment> segments =
                    semanticChunkService.createSegments(pages);

            jobQueueService.updateProgress(
                    jobId,
                    65,
                    "Embedding oluşturuluyor..."
            );

            vectorStoreService.addSegments(segments);

            jobQueueService.updateProgress(
                    jobId,
                    90,
                    "Vektörler kaydediliyor..."
            );

            document.setStatus(DocumentStatus.INDEXED);
            document.setChunkCount(segments.size());
            document.setProcessedAt(LocalDateTime.now());

            documentRepository.save(document);

            jobQueueService.markCompleted(
                    jobId,
                    "Belge başarıyla indekslendi. Chunk sayısı: "
                            + segments.size()
            );

        } catch (Exception exception) {

            log.error(
                    "Belge işleme başarısız. jobId={}, documentId={}",
                    jobId,
                    documentId,
                    exception
            );

            jobQueueService.markFailed(
                    jobId,
                    exception.getMessage()
            );

            documentRepository.findById(documentId)
                    .ifPresent(document -> {
                        document.setStatus(DocumentStatus.FAILED);
                        documentRepository.save(document);
                    });
        }
    }

    private void analyzePages(List<ParsedPage> pages) {

        int visionRequiredCount = 0;
        int visionSuccessCount = 0;
        int visionFailureCount = 0;

        for (ParsedPage page : pages) {

            PageAnalysisDecision decision =
                    pageAnalysisDecisionService.analyze(page);

            log.info(
                    "Sayfa analiz kararı. documentId={}, pageNumber={}, " +
                            "requiresVision={}, reason={}, confidence={}",
                    page.getDocumentId(),
                    page.getPageNumber(),
                    decision.requiresVision(),
                    decision.reason(),
                    decision.confidence()
            );

            if (!decision.requiresVision()) {
                continue;
            }

            visionRequiredCount++;

            Path pageImagePath =
                    createPageImagePath(page);

            if (!Files.exists(pageImagePath)) {

                visionFailureCount++;

                log.warn(
                        "Vision analizi yapılamadı. Sayfa görseli bulunamadı. " +
                                "documentId={}, pageNumber={}, imagePath={}",
                        page.getDocumentId(),
                        page.getPageNumber(),
                        pageImagePath
                );

                continue;
            }

            try {
                String visionDescription =
                        ollamaVisionService.analyzePage(pageImagePath);

                mergeVisionDescription(
                        page,
                        visionDescription
                );

                visionSuccessCount++;

                log.info(
                        "Vision sonucu sayfa metnine eklendi. " +
                                "documentId={}, pageNumber={}, visionLength={}",
                        page.getDocumentId(),
                        page.getPageNumber(),
                        visionDescription.length()
                );

            } catch (RuntimeException exception) {

                visionFailureCount++;

                log.warn(
                        "Vision analizi başarısız oldu. " +
                                "Belge mevcut metinle işlenmeye devam edecek. " +
                                "documentId={}, pageNumber={}",
                        page.getDocumentId(),
                        page.getPageNumber(),
                        exception
                );
            }
        }

        log.info(
                "Sayfa analizleri tamamlandı. totalPages={}, " +
                        "visionRequiredPages={}, visionSuccessPages={}, " +
                        "visionFailurePages={}, textOnlyPages={}",
                pages.size(),
                visionRequiredCount,
                visionSuccessCount,
                visionFailureCount,
                pages.size() - visionRequiredCount
        );
    }

    private Path createPageImagePath(ParsedPage page) {

        return Path.of(
                "data",
                "page-images",
                String.valueOf(page.getDocumentId()),
                "page-" + page.getPageNumber() + ".png"
        );
    }

    private void mergeVisionDescription(
            ParsedPage page,
            String visionDescription
    ) {

        if (visionDescription == null
                || visionDescription.isBlank()) {

            return;
        }

        String existingText = page.getText();

        String visionSection =
                "[SAYFA GÖRSEL ANALİZİ]\n"
                        + visionDescription.trim();

        if (existingText == null
                || existingText.isBlank()) {

            page.setText(visionSection);
            return;
        }

        page.setText(
                existingText.trim()
                        + "\n\n"
                        + visionSection
        );
    }
}