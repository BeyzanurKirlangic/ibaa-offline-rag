package com.ibaa.backend.dictionary;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public class DictionaryImporter {

    private static final Locale TURKISH_LOCALE =
            Locale.forLanguageTag("tr-TR");

    private static final Path SOURCE_FILE =
            Path.of(
                    "dictionary-source",
                    "gts.json"
            );

    private static final Path OUTPUT_FILE =
            Path.of(
                    "src",
                    "main",
                    "resources",
                    "dictionary",
                    "turkish-words.txt"
            );

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private final Set<String> words =
            new TreeSet<>();

    public static void main(String[] args) {
        try {
            new DictionaryImporter().run();
        } catch (Exception exception) {
            System.err.println(
                    "Sözlük oluşturulurken hata meydana geldi:"
            );

            exception.printStackTrace();
            System.exit(1);
        }
    }

    private void run() throws IOException {
        validateSourceFile();

        System.out.println(
                "Kaynak sözlük okunuyor: "
                        + SOURCE_FILE.toAbsolutePath()
        );

        readJsonLines();

        if (words.isEmpty()) {
            throw new IllegalStateException(
                    "JSON içinde kullanılabilir hiçbir "
                            + "\"madde\" alanı bulunamadı."
            );
        }

        writeDictionaryFile();

        System.out.println();
        System.out.println("Sözlük başarıyla oluşturuldu.");
        System.out.println(
                "Toplam kelime sayısı: "
                        + words.size()
        );
        System.out.println(
                "Çıktı dosyası: "
                        + OUTPUT_FILE.toAbsolutePath()
        );
    }

    /*
     * Dosyada her satırda ayrı bir JSON nesnesi bulunuyor.
     * Tüm dosyayı belleğe almak yerine nesneleri sırayla okur.
     */
    private void readJsonLines() throws IOException {
        try (
                InputStream inputStream =
                        new BufferedInputStream(
                                Files.newInputStream(SOURCE_FILE)
                        );

                MappingIterator<JsonNode> iterator =
                        objectMapper
                                .readerFor(JsonNode.class)
                                .readValues(inputStream)
        ) {
            long processedEntryCount = 0;

            while (iterator.hasNextValue()) {
                JsonNode entry =
                        iterator.nextValue();

                collectWord(entry);

                processedEntryCount++;

                if (processedEntryCount % 10_000 == 0) {
                    System.out.println(
                            "İşlenen kayıt: "
                                    + processedEntryCount
                    );
                }
            }

            System.out.println(
                    "Toplam işlenen kayıt: "
                            + processedEntryCount
            );
        }
    }

    private void collectWord(JsonNode entry) {
        if (entry == null || !entry.isObject()) {
            return;
        }

        JsonNode wordNode =
                entry.get("madde");

        if (wordNode == null || !wordNode.isTextual()) {
            return;
        }

        String normalizedWord =
                normalizeWord(wordNode.asText());

        if (isUsableWord(normalizedWord)) {
            words.add(normalizedWord);
        }
    }

    private void validateSourceFile() {
        if (!Files.exists(SOURCE_FILE)) {
            throw new IllegalStateException(
                    "Kaynak JSON dosyası bulunamadı: "
                            + SOURCE_FILE.toAbsolutePath()
            );
        }

        if (!Files.isRegularFile(SOURCE_FILE)) {
            throw new IllegalStateException(
                    "Kaynak yol normal bir dosya değil: "
                            + SOURCE_FILE.toAbsolutePath()
            );
        }
    }

    private String normalizeWord(String value) {
        if (value == null) {
            return "";
        }

        return value
                .trim()
                .toLowerCase(TURKISH_LOCALE)
                .replace('’', '\'')
                .replaceAll("\\s+", " ");
    }

    /*
     * İlk sürümde yalnızca tek parça sözlük maddelerini alır.
     */
    private boolean isUsableWord(String word) {
        if (word == null || word.length() < 2) {
            return false;
        }

        if (word.contains(" ")
                || word.contains("-")
                || word.contains("'")) {

            return false;
        }

        return word.matches(
                "[a-zçğıöşüâîû]+"
        );
    }

    private void writeDictionaryFile() throws IOException {
        Path parentDirectory =
                OUTPUT_FILE.getParent();

        if (parentDirectory != null) {
            Files.createDirectories(parentDirectory);
        }

        try (
                BufferedWriter writer =
                        Files.newBufferedWriter(
                                OUTPUT_FILE,
                                StandardCharsets.UTF_8
                        )
        ) {
            for (String word : words) {
                writer.write(word);
                writer.newLine();
            }
        }
    }
}