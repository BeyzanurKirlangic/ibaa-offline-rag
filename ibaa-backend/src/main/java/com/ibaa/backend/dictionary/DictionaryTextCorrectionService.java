package com.ibaa.backend.dictionary;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class DictionaryTextCorrectionService {

    private static final Pattern WORD_PATTERN =
            Pattern.compile(
                    "[A-Za-zÇĞİÖŞÜçğıöşüÂÎÛâîû]+"
            );

    private final DictionaryService dictionaryService;
    private final DictionarySuggestionService suggestionService;

    public String correctText(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }

        Matcher matcher = WORD_PATTERN.matcher(text);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String originalWord = matcher.group();
            String correctedWord = correctWord(originalWord);

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(correctedWord)
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }

    private String correctWord(String word) {
    if (word == null || word.isBlank()) {
        return word;
    }

    /*
     * Kısa kelimelerde yanlış düzeltme riski yüksektir.
     * Örnek: bu, bir, de, da, mi, ve
     */
    if (word.length() < 5) {
        return word;
    }

    /*
     * Sayı veya harf-sayı karışımı ifadeler korunur.
     */
    if (!word.matches("[A-Za-zÇĞİÖŞÜçğıöşüÂÎÛâîû]+")) {
        return word;
    }

    /*
     * Doğru kelimelere dokunulmaz.
     */
    if (dictionaryService.contains(word)) {
        return word;
    }

    return suggestionService.suggestBest(word);
}
}