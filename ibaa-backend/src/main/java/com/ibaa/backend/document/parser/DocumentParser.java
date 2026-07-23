package com.ibaa.backend.document.parser;

import com.ibaa.backend.entity.Document;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentParser {

    public List<ParsedPage> parse(Document document) {
        try {
            if (document == null) {
                throw new IllegalArgumentException(
                        "Belge bilgisi boş olamaz."
                );
            }

            if (document.getFileName() == null
                    || document.getFileName().isBlank()) {

                throw new IllegalArgumentException(
                        "Belge adı boş olamaz."
                );
            }

            String fileName =
                    document.getFileName().toLowerCase();

            if (fileName.endsWith(".pdf")) {
                return parsePdf(document);
            }

            if (fileName.endsWith(".txt")) {
                return parseTxt(document);
            }

            throw new RuntimeException(
                    "Desteklenmeyen dosya türü: " + fileName
            );

        } catch (Exception exception) {
            throw new RuntimeException(
                    "Belge okunamadı: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    private List<ParsedPage> parsePdf(
            Document document
    ) throws Exception {

        List<ParsedPage> pages = new ArrayList<>();

        Path filePath = Path.of(
                document.getFilePath()
        );

        if (!Files.exists(filePath)) {
            throw new RuntimeException(
                    "PDF dosyası bulunamadı: " + filePath
            );
        }

        try (PDDocument pdf =
                     Loader.loadPDF(filePath.toFile())) {

            int pageCount = pdf.getNumberOfPages();

            PDFTextStripper stripper =
                    new PDFTextStripper();

            /*
             * Metinlerin PDF üzerindeki konumuna göre
             * daha düzgün sırayla çıkarılmasına yardım eder.
             */
            stripper.setSortByPosition(true);

            /*
             * Kelimeler arasındaki boşlukların PDFBox
             * tarafından daha doğru belirlenmesini sağlar.
             */
            stripper.setShouldSeparateByBeads(true);

            for (int pageNumber = 1;
                 pageNumber <= pageCount;
                 pageNumber++) {

                stripper.setStartPage(pageNumber);
                stripper.setEndPage(pageNumber);

                String rawText =
                        stripper.getText(pdf);

                String cleanedText =
                        cleanText(rawText);

                /*
                 * Metni olmayan sayfaları şimdilik atlıyoruz.
                 * Vision entegrasyonunda bu sayfaları ayrıca
                 * değerlendireceğiz.
                 */
                if (cleanedText.isBlank()) {
                    continue;
                }

                pages.add(
                        ParsedPage.builder()
                                .documentId(
                                        document.getId()
                                )
                                .fileName(
                                        document.getFileName()
                                )
                                .pageNumber(pageNumber)
                                .text(cleanedText)
                                .build()
                );
            }
        }

        return pages;
    }

    private List<ParsedPage> parseTxt(
            Document document
    ) throws Exception {

        Path filePath =
                Path.of(document.getFilePath());

        if (!Files.exists(filePath)) {
            throw new RuntimeException(
                    "Metin dosyası bulunamadı: "
                            + filePath
            );
        }

        String rawText =
                Files.readString(filePath);

        String cleanedText =
                cleanText(rawText);

        if (cleanedText.isBlank()) {
            return List.of();
        }

        return List.of(
                ParsedPage.builder()
                        .documentId(document.getId())
                        .fileName(document.getFileName())
                        .pageNumber(1)
                        .text(cleanedText)
                        .build()
        );
    }

    private String cleanText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        return text
                /*
                 * PDF içerisinde oluşabilen null
                 * karakterlerini kaldırır.
                 */
                .replace("\u0000", "")

                /*
                 * Windows ve eski Mac satır sonlarını
                 * standart \n biçimine dönüştürür.
                 */
                .replace("\r\n", "\n")
                .replace("\r", "\n")

                /*
                 * Aynı satırdaki gereksiz boşlukları
                 * temizler fakat satır sonlarını korur.
                 */
                .replaceAll("[\\t ]+", " ")

                /*
                 * Satırların başındaki ve sonundaki
                 * gereksiz boşlukları kaldırır.
                 */
                .replaceAll("(?m)^ +", "")
                .replaceAll("(?m) +$", "")

                /*
                 * Üç veya daha fazla boş satırı
                 * iki satıra indirir.
                 */
                .replaceAll("\\n{3,}", "\n\n")

                .trim();
    }
}