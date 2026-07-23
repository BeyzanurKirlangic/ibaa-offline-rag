package com.ibaa.backend.rag.pipeline;

import com.ibaa.backend.ai.OllamaChatService;
import dev.langchain4j.rag.content.Content;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class LlmRerankerService {

    private static final int MAX_CANDIDATES = 20;
    private static final int MAX_TEXT_LENGTH = 900;

    private static final Pattern ID_PATTERN =
            Pattern.compile("\\bC(\\d+)\\b");

    private final OllamaChatService ollamaChatService;

    public List<Content> rerank(
            String question,
            List<Content> retrievedContents,
            int limit
    ) {
        if (question == null || question.isBlank()) {
            return List.of();
        }

        if (retrievedContents == null
                || retrievedContents.isEmpty()) {
            return List.of();
        }

        if (limit <= 0) {
            return List.of();
        }

        List<Content> candidates =
                retrievedContents.stream()
                        .filter(this::isValidContent)
                        .limit(MAX_CANDIDATES)
                        .toList();

        if (candidates.isEmpty()) {
            return List.of();
        }

        Map<String, Content> candidateMap =
                createCandidateMap(candidates);

        String prompt =
                buildRerankPrompt(
                        question.trim(),
                        candidateMap
                );

        System.out.println(
                "[RERANK] Aday sayısı = "
                        + candidates.size()
        );

        System.out.println(
                "[RERANK] Prompt uzunluğu = "
                        + prompt.length()
        );

        long start =
                System.currentTimeMillis();

        String modelResponse;

        try {
            modelResponse =
                    ollamaChatService.generate(prompt);
        } catch (RuntimeException exception) {
            System.err.println(
                    "[RERANK] Model çağrısı başarısız: "
                            + exception.getMessage()
            );

            return fallback(candidates, limit);
        }

        long duration =
                System.currentTimeMillis() - start;

        System.out.println(
                "[RERANK] Süre = "
                        + duration
                        + " ms"
        );

        System.out.println(
                "[RERANK] Model cevabı = "
                        + modelResponse
        );

        List<Content> selected =
                parseSelectedContents(
                        modelResponse,
                        candidateMap,
                        limit
                );

        if (selected.isEmpty()) {
            System.err.println(
                    "[RERANK] Geçerli aday ID'si bulunamadı. "
                            + "Fallback kullanılacak."
            );

            return fallback(candidates, limit);
        }

        return selected;
    }

    private Map<String, Content> createCandidateMap(
            List<Content> candidates
    ) {
        Map<String, Content> candidateMap =
                new LinkedHashMap<>();

        for (int index = 0;
             index < candidates.size();
             index++) {

            String id = "C" + (index + 1);

            candidateMap.put(
                    id,
                    candidates.get(index)
            );
        }

        return candidateMap;
    }

    private String buildRerankPrompt(
            String question,
            Map<String, Content> candidateMap
    ) {
        StringBuilder candidates =
                new StringBuilder();

        candidateMap.forEach((id, content) -> {
            String fileName =
                    getMetadata(
                            content,
                            "fileName"
                    );

            String pageNumber =
                    getMetadata(
                            content,
                            "pageNumber"
                    );

            String text =
                    truncate(
                            content.textSegment().text()
                    );

            candidates.append("\n")
                    .append("[")
                    .append(id)
                    .append("]\n")
                    .append("Dosya: ")
                    .append(fileName)
                    .append("\n")
                    .append("Sayfa: ")
                    .append(pageNumber)
                    .append("\n")
                    .append("İçerik:\n")
                    .append(text)
                    .append("\n");
        });

        return """
                Sen bir RAG yeniden sıralama sistemisin.

                Görevin kullanıcıya cevap vermek değildir.
                Görevin, kullanıcının sorusunu cevaplamak için en yararlı
                belge parçalarını seçmektir.

                Seçim kuralları:
                - Sorudaki kişi, kurum, bölüm, konu, tarih, yıl ve sayıları dikkatle eşleştir.
                - Sadece benzer kelimeler içerdiği için ilgisiz bir parçayı seçme.
                - Sorudaki kavramların aynı bölüm veya anlam ilişkisi içinde bulunmasına öncelik ver.
                - Başlık ile altındaki açıklama veya tablo arasındaki ilişkiyi dikkate al.
                - Bütçe tablosu, içerik tablosu veya başka bir bölüm soruyu doğrudan cevaplamıyorsa seçme.
                - Kesin cevabı içeren parçaları, yalnızca konuya değinen parçalardan daha üst sıraya koy.
                - En fazla 4 aday seç.
                - Açıklama yazma.
                - Sadece aday kimliklerini önem sırasıyla ve virgülle ayırarak yaz.
                - Örnek çıktı: C7,C2,C11,C4
                - Hiçbir aday yeterli değilse yalnızca NONE yaz.

                SORU:
                %s

                ADAY BELGE PARÇALARI:
                %s

                SEÇİLEN ADAYLAR:
                """.formatted(
                question,
                candidates
        );
    }

    private List<Content> parseSelectedContents(
            String modelResponse,
            Map<String, Content> candidateMap,
            int limit
    ) {
        if (modelResponse == null
                || modelResponse.isBlank()
                || modelResponse
                .trim()
                .equalsIgnoreCase("NONE")) {

            return List.of();
        }

        Matcher matcher =
                ID_PATTERN.matcher(
                        modelResponse.toUpperCase()
                );

        Set<String> selectedIds =
                new LinkedHashSet<>();

        while (matcher.find()
                && selectedIds.size() < limit) {

            selectedIds.add(
                    "C" + matcher.group(1)
            );
        }

        List<Content> selected =
                new ArrayList<>();

        for (String selectedId : selectedIds) {
            Content content =
                    candidateMap.get(selectedId);

            if (content != null) {
                selected.add(content);
            }
        }

        return selected;
    }

    private List<Content> fallback(
            List<Content> candidates,
            int limit
    ) {
        return candidates.stream()
                .limit(limit)
                .toList();
    }

    private boolean isValidContent(
            Content content
    ) {
        return content != null
                && content.textSegment() != null
                && content.textSegment().text() != null
                && !content.textSegment().text().isBlank();
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }

        String cleaned =
                text.trim();

        if (cleaned.length()
                <= MAX_TEXT_LENGTH) {
            return cleaned;
        }

        return cleaned.substring(
                0,
                MAX_TEXT_LENGTH
        ) + "...";
    }

    private String getMetadata(
            Content content,
            String key
    ) {
        String value =
                content.textSegment()
                        .metadata()
                        .getString(key);

        return value == null
                ? ""
                : value;
    }
}