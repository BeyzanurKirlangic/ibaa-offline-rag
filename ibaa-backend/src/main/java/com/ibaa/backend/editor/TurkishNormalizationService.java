package com.ibaa.backend.editor;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TurkishNormalizationService {

    private final Map<String, String> safeCorrections =
            new LinkedHashMap<>();

    public TurkishNormalizationService() {
        safeCorrections.put("hiç bir", "hiçbir");
        safeCorrections.put("birşey", "bir şey");
        safeCorrections.put("bir şeymi", "bir şey mi");
        safeCorrections.put("birde", "bir de");
        safeCorrections.put("yada", "ya da");
        safeCorrections.put("her hangi", "herhangi");
        safeCorrections.put("öncede", "önce de");
        safeCorrections.put("şundada", "şunda da");
        safeCorrections.put("burdada", "burada da");
    }

    public String normalize(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }

        String corrected = text;

        for (Map.Entry<String, String> entry
                : safeCorrections.entrySet()) {

            corrected = replaceIgnoreCase(
                    corrected,
                    entry.getKey(),
                    entry.getValue()
            );
        }

        return corrected;
    }

    private String replaceIgnoreCase(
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
            String found = matcher.group();

            String replacement =
                    Character.isUpperCase(found.codePointAt(0))
                            ? capitalize(correct)
                            : correct;

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(replacement)
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }

    private String capitalize(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }

        return Character.toUpperCase(text.charAt(0))
                + text.substring(1);
    }
}