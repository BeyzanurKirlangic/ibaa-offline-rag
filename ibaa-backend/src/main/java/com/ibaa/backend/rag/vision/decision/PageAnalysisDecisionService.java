package com.ibaa.backend.rag.vision.decision;

import com.ibaa.backend.document.parser.ParsedPage;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
public class PageAnalysisDecisionService {

    private static final int MINIMUM_TEXT_LENGTH = 120;

    private static final int MINIMUM_TABLE_LINE_COUNT = 3;

    /**
     * PDF sayfasından çıkarılan metni inceleyerek
     * Vision analizinin gerekli olup olmadığına otomatik karar verir.
     */
    public PageAnalysisDecision analyze(ParsedPage page) {

        if (page == null) {
            return PageAnalysisDecision.visionRequired(
                    VisionDecisionReason.EMPTY_TEXT_CONTENT,
                    1.0
            );
        }

        String text = normalizeText(page.getText());

        if (text.isBlank()) {
            return PageAnalysisDecision.visionRequired(
                    VisionDecisionReason.EMPTY_TEXT_CONTENT,
                    0.99
            );
        }

        if (text.length() < MINIMUM_TEXT_LENGTH) {
            return PageAnalysisDecision.visionRequired(
                    VisionDecisionReason.LOW_TEXT_CONTENT,
                    0.90
            );
        }

        if (containsPossibleTable(text)) {
            return PageAnalysisDecision.visionRequired(
                    VisionDecisionReason.POSSIBLE_TABLE_CONTENT,
                    0.85
            );
        }

        return PageAnalysisDecision.textOnly(
                VisionDecisionReason.TEXT_SUFFICIENT,
                0.95
        );
    }

    /**
     * Tablo, sütun veya düzenli veri yapısı olabilecek metinleri tespit eder.
     */
    private boolean containsPossibleTable(String text) {

        long pipeCount = text.chars()
                .filter(character -> character == '|')
                .count();

        if (pipeCount >= 4) {
            return true;
        }

        long tabCount = text.chars()
                .filter(character -> character == '\t')
                .count();

        if (tabCount >= 3) {
            return true;
        }

        long tableLikeLineCount = Arrays.stream(text.split("\\R"))
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .filter(this::isTableLikeLine)
                .count();

        return tableLikeLineCount >= MINIMUM_TABLE_LINE_COUNT;
    }

    /**
     * Aynı satırda sütunları ayıran geniş boşluklar bulunuyorsa
     * satır tablo benzeri kabul edilir.
     */
    private boolean isTableLikeLine(String line) {

        String[] columns = line.split("\\s{2,}");

        return columns.length >= 3;
    }

    private String normalizeText(String text) {

        if (text == null) {
            return "";
        }

        return text.trim();
    }
}