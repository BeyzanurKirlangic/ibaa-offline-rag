package com.ibaa.backend.chat;

import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class ChatIntentDetector {

    public ChatIntent detectIntent(String input) {
        if (input == null || input.isBlank()) {
            return ChatIntent.RAG;
        }

        String text = normalize(input);

        /*
         * Öncelik REWRITE isteklerinde.
         * Çünkü bu ifadeler yalnızca yazım değil,
         * anlatım ve akıcılık düzenlemesi ister.
         */
        if (isRewriteRequest(text)) {
            return ChatIntent.REWRITE;
        }

        /*
         * Yazım, imla ve genel metin kontrolü.
         */
        if (isSpellingRequest(text)) {
            return ChatIntent.SPELLING;
        }

        return ChatIntent.RAG;
    }

    private boolean isRewriteRequest(String text) {
        return text.contains("anlatım bozukluğunu düzelt")
                || text.contains("anlatım bozukluklarını düzelt")
                || text.contains("anlatım bozukluğunu gider")
                || text.contains("anlatım bozukluklarını gider")
                || text.contains("daha akıcı hale getir")
                || text.contains("akıcı hale getir")
                || text.contains("daha anlaşılır hale getir")
                || text.contains("okunaklı hale getir")
                || text.contains("cümleleri yeniden düzenle")
                || text.contains("anlatımı düzelt");
    }

    private boolean isSpellingRequest(String text) {
        /*
         * Doğrudan editör komutları.
         */
        boolean hasDirectCommand =
                text.contains("metni düzelt")
                        || text.contains("metni düzenle")
                        || text.contains("yazıyı düzelt")
                        || text.contains("yazıyı düzenle")
                        || text.contains("metni kontrol et")
                        || text.contains("yazıyı kontrol et")
                        || text.contains("metni incele")
                        || text.contains("yazıyı incele")
                        || text.contains("gözden geçir")
                        || text.contains("yazım kontrolü yap")
                        || text.contains("imla kontrolü yap")
                        || text.contains("noktalama kontrolü yap")
                        || text.contains("metni yazım kurallarına göre düzenle")
                        || text.contains("metni yazım kurallarına göre düzelt")
                        || text.contains("yazım kurallarına göre düzenle")
                        || text.contains("yazım kurallarına göre düzelt");

        if (hasDirectCommand) {
            
            return true;
            
        }

        /*
         * Konu + düzeltme eylemi birlikte bulunursa
         * yazım modu seçilir.
         */
        boolean hasEditorTopic =
                text.contains("yazım")
                        || text.contains("imla")
                        || text.contains("noktalama")
                        || text.contains("yazım hatası")
                        || text.contains("yazım hataları")
                        || text.contains("imla hatası")
                        || text.contains("imla hataları")
                        || text.contains("noktalama hatası")
                        || text.contains("noktalama hataları");

        boolean hasCorrectionAction =
                text.contains("düzelt")
                        || text.contains("düzenle")
                        || text.contains("kontrol et")
                        || text.contains("incele")
                        || text.contains("gözden geçir");

        return hasEditorTopic && hasCorrectionAction;
    }

    private String normalize(String text) {
        return text
                .toLowerCase(Locale.forLanguageTag("tr-TR"))
                .replace('â', 'a')
                .replace('î', 'i')
                .replace('û', 'u')
                .replaceAll("[^a-zçğıöşü0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}