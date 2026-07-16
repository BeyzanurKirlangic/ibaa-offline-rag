package com.ibaa.backend.dictionary;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
public class DictionaryService {

    private static final String DICTIONARY_PATH =
            "dictionary/turkish-words.txt";

    private static final Locale TURKISH_LOCALE =
            Locale.forLanguageTag("tr-TR");

    private Set<String> words = Set.of();

    @PostConstruct
    public void loadDictionary() {
        ClassPathResource resource =
                new ClassPathResource(DICTIONARY_PATH);

        if (!resource.exists()) {
            throw new IllegalStateException(
                    "Türkçe sözlük dosyası bulunamadı: "
                            + DICTIONARY_PATH
            );
        }

        Set<String> loadedWords =
                new HashSet<>();

        try (
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        resource.getInputStream(),
                                        StandardCharsets.UTF_8
                                )
                        )
        ) {
            String line;

            while ((line = reader.readLine()) != null) {
                String normalized =
                        normalize(line);

                if (!normalized.isBlank()) {
                    loadedWords.add(normalized);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Türkçe sözlük yüklenemedi.",
                    exception
            );
        }

        words = Collections.unmodifiableSet(loadedWords);

        System.out.println(
                "[DICTIONARY] Yüklenen kelime sayısı: "
                        + words.size()
        );
    }

    public boolean contains(String word) {
        if (word == null || word.isBlank()) {
            return false;
        }

        return words.contains(normalize(word));
    }

    public Set<String> getWords() {
        return words;
    }

    public int size() {
        return words.size();
    }

    private String normalize(String word) {
        return word
                .trim()
                .toLowerCase(TURKISH_LOCALE)
                .replace('â', 'a')
                .replace('î', 'i')
                .replace('û', 'u');
    }
}