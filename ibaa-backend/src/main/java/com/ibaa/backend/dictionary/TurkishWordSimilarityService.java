package com.ibaa.backend.dictionary;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class TurkishWordSimilarityService {

    private static final Locale TURKISH_LOCALE =
            Locale.forLanguageTag("tr-TR");

    /*
     * Türkçe karakterin düz klavyeyle yazılması durumunda
     * değişiklik daha düşük maliyetli kabul edilir.
     */
    private static final Map<Character, Character> DIACRITIC_EQUIVALENTS =
            Map.of(
                    'ç', 'c',
                    'ğ', 'g',
                    'ı', 'i',
                    'ö', 'o',
                    'ş', 's',
                    'ü', 'u'
            );

    /*
     * Türkçe Q klavyede birbirine yakın tuşlar.
     */
    private static final Map<Character, Set<Character>> KEYBOARD_NEIGHBORS =
            Map.ofEntries(
                    Map.entry('q', Set.of('w', 'a')),
                    Map.entry('w', Set.of('q', 'e', 'a', 's')),
                    Map.entry('e', Set.of('w', 'r', 's', 'd')),
                    Map.entry('r', Set.of('e', 't', 'd', 'f')),
                    Map.entry('t', Set.of('r', 'y', 'f', 'g')),
                    Map.entry('y', Set.of('t', 'u', 'g', 'h')),
                    Map.entry('u', Set.of('y', 'ı', 'h', 'j')),
                    Map.entry('ı', Set.of('u', 'o', 'j', 'k')),
                    Map.entry('o', Set.of('ı', 'p', 'k', 'l')),
                    Map.entry('p', Set.of('o', 'ğ', 'l', 'ş')),
                    Map.entry('ğ', Set.of('p', 'ü', 'ş', 'i')),
                    Map.entry('ü', Set.of('ğ', 'i')),

                    Map.entry('a', Set.of('q', 'w', 's', 'z')),
                    Map.entry('s', Set.of('a', 'w', 'e', 'd', 'x', 'z')),
                    Map.entry('d', Set.of('s', 'e', 'r', 'f', 'c', 'x')),
                    Map.entry('f', Set.of('d', 'r', 't', 'g', 'v', 'c')),
                    Map.entry('g', Set.of('f', 't', 'y', 'h', 'b', 'v')),
                    Map.entry('h', Set.of('g', 'y', 'u', 'j', 'n', 'b')),
                    Map.entry('j', Set.of('h', 'u', 'ı', 'k', 'm', 'n')),
                    Map.entry('k', Set.of('j', 'ı', 'o', 'l', 'm')),
                    Map.entry('l', Set.of('k', 'o', 'p', 'ş', 'ö')),
                    Map.entry('ş', Set.of('l', 'p', 'ğ', 'i', 'ö')),
                    Map.entry('i', Set.of('ş', 'ğ', 'ü')),

                    Map.entry('z', Set.of('a', 's', 'x')),
                    Map.entry('x', Set.of('z', 's', 'd', 'c')),
                    Map.entry('c', Set.of('x', 'd', 'f', 'v')),
                    Map.entry('v', Set.of('c', 'f', 'g', 'b')),
                    Map.entry('b', Set.of('v', 'g', 'h', 'n')),
                    Map.entry('n', Set.of('b', 'h', 'j', 'm')),
                    Map.entry('m', Set.of('n', 'j', 'k', 'ö')),
                    Map.entry('ö', Set.of('m', 'l', 'ş'))
            );

    public double calculate(String first, String second) {
        String source = normalize(first);
        String target = normalize(second);

        int sourceLength = source.length();
        int targetLength = target.length();

        double[][] distance =
                new double[sourceLength + 1][targetLength + 1];

        for (int i = 0; i <= sourceLength; i++) {
            distance[i][0] = i;
        }

        for (int j = 0; j <= targetLength; j++) {
            distance[0][j] = j;
        }

        for (int i = 1; i <= sourceLength; i++) {
            for (int j = 1; j <= targetLength; j++) {
                char sourceCharacter =
                        source.charAt(i - 1);

                char targetCharacter =
                        target.charAt(j - 1);

                double substitutionCost =
                        substitutionCost(
                                sourceCharacter,
                                targetCharacter
                        );

                double deletion =
                        distance[i - 1][j] + 1.0;

                double insertion =
                        distance[i][j - 1] + 1.0;

                double substitution =
                        distance[i - 1][j - 1]
                                + substitutionCost;

                double best =
                        Math.min(
                                Math.min(deletion, insertion),
                                substitution
                        );

                /*
                 * Yan yana iki harfin yanlış sırada yazılmasını
                 * düşük maliyetli kabul eder:
                 *
                 * bilgsiayar → bilgisayar
                 */
                if (i > 1
                        && j > 1
                        && source.charAt(i - 1)
                        == target.charAt(j - 2)
                        && source.charAt(i - 2)
                        == target.charAt(j - 1)) {

                    double transposition =
                            distance[i - 2][j - 2] + 0.75;

                    best = Math.min(best, transposition);
                }

                distance[i][j] = best;
            }
        }

        return distance[sourceLength][targetLength];
    }

    public int commonPrefixLength(
            String first,
            String second
    ) {
        String normalizedFirst =
                normalize(first);

        String normalizedSecond =
                normalize(second);

        int maximumLength =
                Math.min(
                        normalizedFirst.length(),
                        normalizedSecond.length()
                );

        int prefixLength = 0;

        while (prefixLength < maximumLength
                && normalizedFirst.charAt(prefixLength)
                == normalizedSecond.charAt(prefixLength)) {

            prefixLength++;
        }

        return prefixLength;
    }

    public boolean areFirstCharactersCompatible(
            String first,
            String second
    ) {
        String normalizedFirst = normalize(first);
        String normalizedSecond = normalize(second);

        if (normalizedFirst.isBlank()
                || normalizedSecond.isBlank()) {

            return false;
        }

        char firstCharacter =
                normalizedFirst.charAt(0);

        char secondCharacter =
                normalizedSecond.charAt(0);

        return substitutionCost(
                firstCharacter,
                secondCharacter
        ) <= 0.5;
    }

    private double substitutionCost(
            char first,
            char second
    ) {
        if (first == second) {
            return 0.0;
        }

        if (areDiacriticEquivalent(first, second)) {
            return 0.25;
        }

        if (areKeyboardNeighbors(first, second)) {
            return 0.5;
        }

        return 1.0;
    }

    private boolean areDiacriticEquivalent(
            char first,
            char second
    ) {
        Character firstPlain =
                DIACRITIC_EQUIVALENTS.get(first);

        Character secondPlain =
                DIACRITIC_EQUIVALENTS.get(second);

        return firstPlain != null
                && firstPlain == second
                || secondPlain != null
                && secondPlain == first;
    }

    private boolean areKeyboardNeighbors(
            char first,
            char second
    ) {
        return KEYBOARD_NEIGHBORS
                .getOrDefault(first, Set.of())
                .contains(second);
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }

        return value
                .trim()
                .toLowerCase(TURKISH_LOCALE);
    }
}