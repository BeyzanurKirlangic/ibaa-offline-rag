package com.ibaa.backend.editor;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RuleBasedSpellingCorrector {

    private final Map<String, String> corrections =
            new LinkedHashMap<>();

    public RuleBasedSpellingCorrector() {
        corrections.put("herkez", "herkes");
        corrections.put("yanlız", "yalnız");
        corrections.put("birşey", "bir şey");
        corrections.put("bişey", "bir şey");
        corrections.put("hiç bir", "hiçbir");
        corrections.put("her hangi", "herhangi");
        corrections.put("yada", "ya da");
        corrections.put("bide", "bir de");
        corrections.put("şundada", "şunda da");
        corrections.put("burdada", "burada da");
        corrections.put("ordada", "orada da");
        corrections.put("gelicem", "geleceğim");
        corrections.put("gelicek", "gelecek");
        corrections.put("yapıcam", "yapacağım");
        corrections.put("yapcam", "yapacağım");
        corrections.put("edicek", "edecek");
        corrections.put("olucak", "olacak");
        corrections.put("deyil", "değil");
        corrections.put("şirket ce", "şirketçe");
    }

    public String correct(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String corrected = text;

        for (Map.Entry<String, String> entry
                : corrections.entrySet()) {

            corrected = replacePreservingCase(
                    corrected,
                    entry.getKey(),
                    entry.getValue()
            );
        }

        return corrected;
    }

    private String replacePreservingCase(
            String text,
            String incorrect,
            String correct
    ) {
        Pattern pattern = Pattern.compile(
                "(?iu)(?<![\\p{L}\\p{N}])"
                        + Pattern.quote(incorrect)
                        + "(?![\\p{L}\\p{N}])"
        );

        Matcher matcher = pattern.matcher(text);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String matchedText = matcher.group();

            String replacement =
                    startsWithUppercase(matchedText)
                            ? capitalizeFirstLetter(correct)
                            : correct;

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(replacement)
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }

    private boolean startsWithUppercase(String text) {
        return !text.isBlank()
                && Character.isUpperCase(
                        text.codePointAt(0)
                );
    }

    private String capitalizeFirstLetter(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }

        int firstCodePoint = text.codePointAt(0);
        int firstLength = Character.charCount(firstCodePoint);

        return new String(
                Character.toChars(
                        Character.toUpperCase(firstCodePoint)
                )
        ) + text.substring(firstLength);
    }
}