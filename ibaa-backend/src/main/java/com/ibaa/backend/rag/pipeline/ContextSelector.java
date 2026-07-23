package com.ibaa.backend.rag.pipeline;

import dev.langchain4j.rag.content.Content;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ContextSelector {

    public List<Content> select(
            String question,
            List<Content> contents,
            int limit
    ) {
        if (question == null || question.isBlank()) {
            return List.of();
        }

        if (contents == null || contents.isEmpty()) {
            return List.of();
        }

        if (limit <= 0) {
            return List.of();
        }

        String normalizedQuestion = normalize(question);
        Set<String> questionKeywords =
                extractKeywords(normalizedQuestion);

        return contents.stream()
                .filter(content ->
                        content != null
                                && content.textSegment() != null
                                && content.textSegment().text() != null
                                && !content.textSegment().text().isBlank()
                )
                .sorted((first, second) -> {
                    int firstScore = calculateScore(
                            normalizedQuestion,
                            questionKeywords,
                            first.textSegment().text()
                    );

                    int secondScore = calculateScore(
                            normalizedQuestion,
                            questionKeywords,
                            second.textSegment().text()
                    );

                    return Integer.compare(
                            secondScore,
                            firstScore
                    );
                })
                .limit(limit)
                .toList();
    }

    private int calculateScore(
            String normalizedQuestion,
            Set<String> questionKeywords,
            String text
    ) {
        String normalizedText = normalize(text);

        if (normalizedText.isBlank()) {
            return 0;
        }

        int score = 0;
        int matchedKeywordCount = 0;
        int totalOccurrences = 0;

        /*
         * Sorudaki anlamlı anahtar kelimelerin chunk içinde
         * bulunup bulunmadığını kontrol eder.
         */
        for (String keyword : questionKeywords) {
            int occurrenceCount =
                    countOccurrences(normalizedText, keyword);

            if (occurrenceCount > 0) {
                matchedKeywordCount++;
                totalOccurrences += occurrenceCount;

                score += keywordWeight(keyword);

                /*
                 * Aynı kelimenin birkaç defa geçmesi ilgili
                 * chunk için küçük bir ek avantaj sağlar.
                 * Çok uzun belgelerin aşırı puan almaması için
                 * tekrar bonusu sınırlandırılır.
                 */
                score += Math.min(occurrenceCount - 1, 3);
            }
        }

        /*
         * Bir chunk sorudaki anahtar kelimelerin çoğunu birlikte
         * içeriyorsa güçlü bir kapsam bonusu alır.
         */
        if (!questionKeywords.isEmpty()) {
            double coverage =
                    (double) matchedKeywordCount
                            / questionKeywords.size();

            if (coverage >= 1.0) {
                score += 20;
            } else if (coverage >= 0.75) {
                score += 12;
            } else if (coverage >= 0.50) {
                score += 6;
            }
        }

        /*
         * Sorunun tamamı veya büyük bir bölümü chunk içinde
         * aynı sırayla geçiyorsa tam ifade bonusu uygulanır.
         */
        if (normalizedQuestion.length() >= 8
                && normalizedText.contains(normalizedQuestion)) {
            score += 25;
        }

        /*
         * Sorudaki önemli kelimeler chunk'ın başlangıcında
         * bulunuyorsa başlık veya bölüm adı olma ihtimali yüksektir.
         */
        String beginning =
                normalizedText.substring(
                        0,
                        Math.min(300, normalizedText.length())
                );

        int beginningMatches = 0;

        for (String keyword : questionKeywords) {
            if (beginning.contains(keyword)) {
                beginningMatches++;
            }
        }

        score += beginningMatches * 2;

        /*
         * Birden fazla farklı anahtar kelimenin aynı chunk'ta
         * bulunmasını ödüllendirir.
         */
        if (matchedKeywordCount >= 2) {
            score += matchedKeywordCount * 2;
        }

        /*
         * Aşırı kelime tekrarının sonucu kontrol etmesini önler.
         */
        score += Math.min(totalOccurrences, 8);

        return score;
    }

    private int keywordWeight(String keyword) {
        /*
         * Yıl, tarih, tutar ve madde numarası gibi sayısal
         * ifadelerde tam eşleşme önemlidir.
         */
        if (keyword.matches("\\d+")) {
            return 6;
        }

        /*
         * Daha uzun kelimeler genellikle daha ayırt edicidir.
         */
        if (keyword.length() >= 10) {
            return 5;
        }

        if (keyword.length() >= 7) {
            return 4;
        }

        return 3;
    }

    private int countOccurrences(
            String text,
            String keyword
    ) {
        if (text.isBlank() || keyword.isBlank()) {
            return 0;
        }

        int count = 0;
        int searchIndex = 0;

        while (true) {
            int foundIndex =
                    text.indexOf(keyword, searchIndex);

            if (foundIndex < 0) {
                break;
            }

            count++;
            searchIndex =
                    foundIndex + keyword.length();
        }

        return count;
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
                "dahi",
                "olan",
                "olarak",
                "hakkında",
                "göre",
                "mıdır",
                "midir",
                "mudur",
                "müdür"
        );

        return Arrays.stream(
                        normalize(text).split("\\s+")
                )
                .filter(word -> !word.isBlank())
                .filter(word ->
                        word.matches("\\d+")
                                || word.length() >= 3
                )
                .filter(word ->
                        !stopWords.contains(word)
                )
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
}