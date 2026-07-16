package com.ibaa.backend.dictionary;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DictionarySuggestionService {

    private static final Locale TURKISH_LOCALE =
            Locale.forLanguageTag("tr-TR");

    private static final int MAX_LENGTH_DIFFERENCE = 2;

    /*
     * Adayın kabul edilebileceği en yüksek ağırlıklı mesafe.
     */
    private static final double MAX_ALLOWED_DISTANCE = 1.50;

    /*
     * Otomatik düzeltme için daha sıkı eşik.
     */
    private static final double AUTO_CORRECTION_THRESHOLD = 1.00;

    /*
     * En iyi iki aday birbirine fazla yakınsa
     * sistem otomatik karar vermez.
     */
    private static final double MINIMUM_SCORE_GAP = 0.50;

    private final DictionaryService dictionaryService;

    private final TurkishWordSimilarityService
            similarityService;

    public List<String> suggest(String inputWord) {
        return findCandidates(inputWord)
                .stream()
                .limit(5)
                .map(Candidate::word)
                .toList();
    }

    /*
     * Güvenli bir aday yoksa orijinal kelimeyi döndürür.
     */
    public String suggestBest(String inputWord) {
        if (inputWord == null || inputWord.isBlank()) {
            return inputWord;
        }

        String normalizedInput =
                normalize(inputWord);

        if (dictionaryService.contains(normalizedInput)) {
            return normalizedInput;
        }

        List<Candidate> candidates =
                findCandidates(normalizedInput);

        if (candidates.isEmpty()) {
            return inputWord;
        }

        Candidate bestCandidate =
                candidates.getFirst();

        /*
         * En iyi adayın kendisi de yeterince yakın değilse
         * kelime değiştirilmez.
         */
        if (bestCandidate.distance()
                > AUTO_CORRECTION_THRESHOLD) {

            return inputWord;
        }

        /*
         * İkinci aday en iyi adaya çok yakınsa seçim belirsizdir.
         * Yanlış düzeltme yapmamak için kelime korunur.
         */
        if (candidates.size() > 1) {
            Candidate secondCandidate =
                    candidates.get(1);

            double scoreGap =
                    secondCandidate.score()
                            - bestCandidate.score();

            if (scoreGap < MINIMUM_SCORE_GAP) {
                return inputWord;
            }
        }

        return preserveCapitalization(
                inputWord,
                bestCandidate.word()
        );
    }

    private List<Candidate> findCandidates(
            String inputWord
    ) {
        if (inputWord == null || inputWord.isBlank()) {
            return List.of();
        }

        String normalizedInput =
                normalize(inputWord);

        if (normalizedInput.length() < 3) {
            return List.of();
        }

        if (dictionaryService.contains(normalizedInput)) {
            return List.of(
                    new Candidate(
                            normalizedInput,
                            0.0,
                            0,
                            0.0
                    )
            );
        }

        int inputLength =
                normalizedInput.length();

        return dictionaryService.getWords()
                .stream()

                /*
                 * Uzunluk farkı çok yüksek adayları eler.
                 */
                .filter(candidate ->
                        Math.abs(
                                candidate.length()
                                        - inputLength
                        ) <= MAX_LENGTH_DIFFERENCE
                )

                /*
                 * İlk harf tamamen farklı olsa bile klavye
                 * komşusu veya Türkçe karakter karşılığıysa
                 * aday değerlendirilir.
                 */
                .filter(candidate -> {
                    int commonPrefixLength =
                            similarityService.commonPrefixLength(
                                    normalizedInput,
                                    candidate
                        );

                    boolean firstCharacterCompatible =
                            similarityService
                                    .areFirstCharactersCompatible(
                                            normalizedInput,
                                            candidate
                                    );

                    boolean onlyFirstCharacterMayBeWrong =
                            normalizedInput.length() == candidate.length()
                                    && normalizedInput.substring(1)
                                    .equals(candidate.substring(1));

                    return firstCharacterCompatible
                            || commonPrefixLength >= 2
                            || onlyFirstCharacterMayBeWrong;
                })

                .map(candidate ->
                        createCandidate(
                                normalizedInput,
                                candidate
                        )
                )

                .filter(candidate ->
                        candidate.distance()
                                <= MAX_ALLOWED_DISTANCE
                )

                .sorted(
                        Comparator
                                .comparingDouble(
                                        Candidate::score
                                )
                                .thenComparingDouble(
                                        Candidate::distance
                                )
                                .thenComparing(
                                        Candidate::word
                                )
                )

                .limit(10)
                .toList();
    }

    private Candidate createCandidate(
            String input,
            String candidate
    ) {
        double distance =
                similarityService.calculate(
                        input,
                        candidate
                );

        int commonPrefixLength =
                similarityService.commonPrefixLength(
                        input,
                        candidate
                );

        /*
         * Ortak başlangıç uzadıkça adayın skoru düşer
         * ve daha üst sıraya çıkar.
         */
        double prefixBonus =
                Math.min(
                        commonPrefixLength * 0.08,
                        0.40
                );

        double score =
                distance - prefixBonus;

        return new Candidate(
                candidate,
                distance,
                commonPrefixLength,
                score
        );
    }

    private String preserveCapitalization(
            String original,
            String correction
    ) {
        if (original == null
                || original.isBlank()
                || correction == null
                || correction.isBlank()) {

            return correction;
        }

        if (!Character.isUpperCase(
                original.codePointAt(0)
        )) {
            return correction;
        }

        int firstCodePoint =
                correction.codePointAt(0);

        int firstCharacterLength =
                Character.charCount(firstCodePoint);

        String uppercaseFirstCharacter =
                new String(
                        Character.toChars(
                                Character.toUpperCase(
                                        firstCodePoint
                                )
                        )
                );

        return uppercaseFirstCharacter
                + correction.substring(
                firstCharacterLength
        );
    }

    private String normalize(String word) {
        return word
                .trim()
                .toLowerCase(TURKISH_LOCALE);
    }

    private record Candidate(
            String word,
            double distance,
            int commonPrefixLength,
            double score
    ) {
    }
}