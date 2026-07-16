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

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RagService {

    private final VectorStoreService vectorStoreService;
    private final OllamaChatService ollamaChatService;
    

    public AskResponse ask(String question) {
        if (question == null || question.isBlank()) {
            throw new RuntimeException("Soru boş olamaz.");
        }

        long retrievalStart = System.currentTimeMillis();

        ContentRetriever retriever =
                EmbeddingStoreContentRetriever.builder()
                        .embeddingStore(
                                vectorStoreService.getEmbeddingStore()
                        )
                        .embeddingModel(
                                vectorStoreService.getEmbeddingModel()
                        )
                        .maxResults(8)
                        .minScore(0.55)
                        .build();

        List<Content> retrievedContents =
                retriever.retrieve(Query.from(question));

        List<Content> contents =
                rerankByKeywords(question, retrievedContents)
                        .stream()
                        .limit(3)
                        .toList();

        long retrievalDuration =
                System.currentTimeMillis() - retrievalStart;

        System.out.println(
                "[RAG] Retrieval süresi: "
                        + retrievalDuration
                        + " ms"
        );

        System.out.println("==================================");
        System.out.println("SORU = " + question);
        System.out.println(
                "Bulunan chunk sayısı = " + contents.size()
        );

        for (Content content : contents) {
            System.out.println("----------------------------------");
            System.out.println(
                    content.textSegment().text()
            );
        }

        System.out.println("==================================");

        if (contents.isEmpty()) {
            return AskResponse.builder()
                    .answer(
                            "Bu bilgi yüklenen belgelerde bulunamadı."
                    )
                    .sources(List.of())
                    .build();
        }

        String context = contents.stream()
                .map(content -> content.textSegment().text())
                .collect(
                        Collectors.joining(
                                "\n\n---\n\n"
                        )
                );

        String prompt = buildRagPrompt(
                question,
                context
        );

        long generationStart =
                System.currentTimeMillis();

        String answer =
                ollamaChatService.generate(prompt);

        long generationDuration =
                System.currentTimeMillis() - generationStart;

        System.out.println(
                "[RAG] Qwen cevap süresi: "
                        + generationDuration
                        + " ms"
        );

        List<SourceResponse> sources =
                contents.stream()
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

        return AskResponse.builder()
                .answer(answer)
                .sources(sources)
                .build();
    }

    


    private List<Content> rerankByKeywords(
            String question,
            List<Content> contents
    ) {
        Set<String> questionKeywords =
                extractKeywords(question);

        return contents.stream()
                .sorted((first, second) -> {
                    int firstScore = keywordScore(
                            questionKeywords,
                            first.textSegment().text()
                    );

                    int secondScore = keywordScore(
                            questionKeywords,
                            second.textSegment().text()
                    );

                    return Integer.compare(
                            secondScore,
                            firstScore
                    );
                })
                .toList();
    }

    private int keywordScore(
            Set<String> questionKeywords,
            String text
    ) {
        if (text == null || text.isBlank()) {
            return 0;
        }

        String normalizedText = normalize(text);
        int score = 0;

        for (String keyword : questionKeywords) {
            if (normalizedText.contains(keyword)) {
                score++;
            }
        }

        return score;
    }

    private Set<String> extractKeywords(String text) {
        Set<String> stopWords = Set.of(
                "ne",
                "nedir",
                "nasıl",
                "hangi",
                "kim",
                "kaç",
                "mi",
                "mı",
                "mu",
                "mü",
                "ve",
                "veya",
                "ile",
                "için",
                "bir",
                "bu",
                "şu",
                "o",
                "da",
                "de",
                "teslim",
                "etmelidir",
                "eder",
                "edilir",
                "olan",
                "olarak"
        );

        return Arrays.stream(
                        normalize(text).split("\\s+")
                )
                .filter(word -> word.length() >= 3)
                .filter(word -> !stopWords.contains(word))
                .collect(Collectors.toSet());
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }

        return text
                .toLowerCase(
                        Locale.forLanguageTag("tr-TR")
                )
                .replaceAll(
                        "[^a-zçğıöşü0-9\\s]",
                        " "
                )
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String buildRagPrompt(
            String question,
            String context
    ) {
        return """
                Sen İBAA isimli tamamen çevrimdışı çalışan bir belge asistanısın.

                Kullanıcının sorusunu yalnızca BAĞLAM bölümündeki bilgilere göre cevapla.

                Kurallar:
                - Sadece sorulan konuya cevap ver.
                - Konu dışındaki bağlam parçalarını kullanma.
                - Aynı bilgiyi tekrarlama.
                - Cevabı en fazla 4 kısa maddeyle ver.
                - Kendi genel bilgini kullanma.
                - Cevap bağlamda yoksa yalnızca şunu yaz:
                  "Bu bilgi yüklenen belgelerde bulunamadı."

                BAĞLAM:
                %s

                SORU:
                %s

                CEVAP:
                """.formatted(context, question);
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

        return cleaned.substring(0, 180) + "...";
    }
}