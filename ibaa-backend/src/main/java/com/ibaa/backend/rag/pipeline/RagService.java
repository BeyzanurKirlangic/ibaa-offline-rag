package com.ibaa.backend.rag.pipeline;

import com.ibaa.backend.ai.OllamaChatService;
import com.ibaa.backend.dto.response.AskResponse;
import com.ibaa.backend.dto.response.SourceResponse;
import com.ibaa.backend.rag.embedding.VectorStoreService;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RagService {

    private static final String NOT_FOUND_MESSAGE =
            "Bu bilgi yüklenen belgelerde bulunamadı.";

    private final VectorStoreService vectorStoreService;
    private final OllamaChatService ollamaChatService;
    private final LlmRerankerService llmRerankerService;

    public AskResponse ask(String question) {
        if (question == null || question.isBlank()) {
            throw new RuntimeException(
                    "Soru boş olamaz."
            );
        }

        String cleanedQuestion = question.trim();

        long retrievalStart =
                System.currentTimeMillis();

        ContentRetriever retriever =
                EmbeddingStoreContentRetriever.builder()
                        .embeddingStore(
                                vectorStoreService
                                        .getEmbeddingStore()
                        )
                        .embeddingModel(
                                vectorStoreService
                                        .getEmbeddingModel()
                        )
                        .maxResults(30)
                        .minScore(0.40)
                        .build();

        /*
         * Sorguya artık belgeye özel kelimeler eklenmiyor.
         * Kullanıcının gerçek sorusu doğrudan embedding
         * modeline gönderiliyor.
         */
        List<Content> retrievedContents =
                retriever.retrieve(
                        Query.from(cleanedQuestion)
                );

        /*
         * İlk retrieval sonucundan soruyla en alakalı
         * dört içerik genel kurallarla seçiliyor.
         */
        List<Content> contents =
                llmRerankerService.rerank(
                        cleanedQuestion,
                        retrievedContents,
                        4
                );

        long retrievalDuration =
                System.currentTimeMillis()
                        - retrievalStart;

        logRetrievalResult(
                cleanedQuestion,
                retrievedContents,
                contents,
                retrievalDuration
        );

        if (contents.isEmpty()) {
            return AskResponse.builder()
                    .answer(NOT_FOUND_MESSAGE)
                    .sources(List.of())
                    .build();
        }

        /*
         * compressContext kaldırıldı.
         *
         * ContextSelector tarafından seçilen chunk'ların
         * tamamı modele gönderilir. Böylece bir anahtar
         * kelimenin çevresinden rastgele karakter kesilmez.
         */
        String context = contents.stream()
                .map(content ->
                        content.textSegment().text()
                )
                .collect(
                        Collectors.joining(
                                "\n\n"
                                        + "--- BELGE PARÇASI ---"
                                        + "\n\n"
                        )
                );

        String prompt =
                buildRagPrompt(
                        cleanedQuestion,
                        context
                );

        System.out.println(
                "[RAG] Prompt uzunluğu = "
                        + prompt.length()
        );

        long generationStart =
                System.currentTimeMillis();

        String answer =
                ollamaChatService.generate(prompt);

        long generationDuration =
                System.currentTimeMillis()
                        - generationStart;

        System.out.println(
                "[RAG] Qwen cevap süresi: "
                        + generationDuration
                        + " ms"
        );

        List<SourceResponse> sources =
                createSources(contents);

        return AskResponse.builder()
                .answer(answer)
                .sources(sources)
                .build();
    }

    private void logRetrievalResult(
            String question,
            List<Content> retrievedContents,
            List<Content> selectedContents,
            long retrievalDuration
    ) {
        System.out.println(
                "[RAG] Retrieval süresi: "
                        + retrievalDuration
                        + " ms"
        );

        System.out.println(
                "[RAG] Retriever sonucu: "
                        + retrievedContents.size()
        );

        System.out.println(
                "[RAG] Seçilen chunk sayısı: "
                        + selectedContents.size()
        );

        System.out.println(
                "=================================="
        );

        System.out.println(
                "SORU = " + question
        );

        for (Content content : selectedContents) {
            TextSegment segment =
                    content.textSegment();

            System.out.println(
                    "----------------------------------"
            );

            System.out.println(
                    "Dosya: "
                            + segment.metadata()
                                    .getString("fileName")
            );

            System.out.println(
                    "Sayfa: "
                            + segment.metadata()
                                    .getString("pageNumber")
            );

            System.out.println(
                    segment.text()
            );
        }

        System.out.println(
                "=================================="
        );
    }

    private String buildRagPrompt(
            String question,
            String context
    ) {
        return """
                Sen İBAA isimli tamamen çevrimdışı çalışan bir belge asistanısın.

                Kullanıcının sorusunu yalnızca BAĞLAM bölümündeki belge parçalarına göre cevapla.

                Kurallar:
                - Yalnızca sorulan konuya cevap ver.
                - BAĞLAM içinde bulunmayan bilgileri ekleme.
                - Kendi genel bilgini kullanma.
                - Belge parçalarında birbiriyle ilgisiz bölümler varsa kullanma.
                - İsimleri, tarihleri, yılları, miktarları ve madde numaralarını dikkatli eşleştir.
                - Aynı bilgiyi tekrar etme.
                - Sorunun gerektirdiği ayrıntıyı koruyarak açık ve kısa cevap ver.
                - Bir liste soruluyorsa kısa maddeler kullan.
                - Kesin kanıt bulunmuyorsa yalnızca şu cümleyi yaz:
                  Bu bilgi yüklenen belgelerde bulunamadı.

                BAĞLAM:
                %s

                SORU:
                %s

                CEVAP:
                """.formatted(context, question);
    }

    private List<SourceResponse> createSources(
            List<Content> contents
    ) {
        return contents.stream()
                .map(content -> {
                    TextSegment segment =
                            content.textSegment();

                    String documentId =
                            segment.metadata()
                                    .getString("documentId");

                    String pageNumber =
                            segment.metadata()
                                    .getString("pageNumber");

                    return SourceResponse.builder()
                            .documentId(documentId)
                            .fileName(
                                    segment.metadata()
                                            .getString("fileName")
                            )
                            .pageNumber(pageNumber)
                            .chunkIndex(
                                    segment.metadata()
                                            .getString("chunkIndex")
                            )
                            .preview(
                                    createPreview(
                                            segment.text()
                                    )
                            )
                            .openUrl(
                                    "/api/documents/"
                                            + documentId
                                            + "/file#page="
                                            + pageNumber
                            )
                            .build();
                })
                .toList();
    }

    private String createPreview(String text) {
        if (text == null) {
            return "";
        }

        String cleaned = text
                .replaceAll("\\s+", " ")
                .trim();

        if (cleaned.length() <= 180) {
            return cleaned;
        }

        return cleaned.substring(0, 180)
                + "...";
    }
}