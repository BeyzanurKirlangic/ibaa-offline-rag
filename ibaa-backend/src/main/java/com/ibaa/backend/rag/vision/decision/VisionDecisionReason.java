package com.ibaa.backend.rag.vision.decision;

public enum VisionDecisionReason {

    TEXT_SUFFICIENT(
            "Sayfadaki metin içeriği yeterli."
    ),

    LOW_TEXT_CONTENT(
            "Sayfadan çok az metin çıkarıldı."
    ),

    EMPTY_TEXT_CONTENT(
            "Sayfadan metin çıkarılamadı."
    ),

    POSSIBLE_TABLE_CONTENT(
            "Sayfada tablo veya sütun yapısı bulunabilir."
    ),

    POSSIBLE_VISUAL_CONTENT(
            "Sayfada görsel, şema veya diyagram bulunabilir."
    ),

    IMAGE_NOT_AVAILABLE(
            "Sayfanın render edilmiş görseli bulunamadı."
    ),

    VISION_DISABLED(
            "Vision özelliği kullanıma hazır değil."
    ),

    FORCED_ANALYSIS(
            "Vision analizi açıkça talep edildi."
    );

    private final String description;

    VisionDecisionReason(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}