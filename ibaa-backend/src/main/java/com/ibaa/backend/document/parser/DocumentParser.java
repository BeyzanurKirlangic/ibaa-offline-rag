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
            String fileName = document.getFileName().toLowerCase();

            if (fileName.endsWith(".pdf")) {
                return parsePdf(document);
            }

            if (fileName.endsWith(".txt")) {
                return parseTxt(document);
            }

            throw new RuntimeException("Desteklenmeyen dosya türü: " + fileName);

        } catch (Exception e) {
            throw new RuntimeException("Belge okunamadı: " + e.getMessage(), e);
        }
    }

    private List<ParsedPage> parsePdf(Document document) throws Exception {
        List<ParsedPage> pages = new ArrayList<>();
        Path filePath = Path.of(document.getFilePath());

        try (PDDocument pdf = Loader.loadPDF(filePath.toFile())) {
            int pageCount = pdf.getNumberOfPages();

            for (int i = 1; i <= pageCount; i++) {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setStartPage(i);
                stripper.setEndPage(i);

                String text = cleanText(stripper.getText(pdf));

                if (!text.isBlank()) {
                    pages.add(ParsedPage.builder()
                            .documentId(document.getId())
                            .fileName(document.getFileName())
                            .pageNumber(i)
                            .text(text)
                            .build());
                }
            }
        }

        return pages;
    }

    private List<ParsedPage> parseTxt(Document document) throws Exception {
        Path filePath = Path.of(document.getFilePath());

        String text = cleanText(Files.readString(filePath));

        return List.of(
                ParsedPage.builder()
                        .documentId(document.getId())
                        .fileName(document.getFileName())
                        .pageNumber(1)
                        .text(text)
                        .build()
        );
    }

    private String cleanText(String text) {
        if (text == null) {
            return "";
        }

        return text
                .replace("\u0000", "")
                .replaceAll("\\s+", " ")
                .trim();
    }
}