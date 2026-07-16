package com.ibaa.backend.editor;

import com.ibaa.backend.ai.OllamaChatService;
import com.ibaa.backend.dictionary.DictionaryTextCorrectionService;
import com.ibaa.backend.dto.response.AskResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;


import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TurkishEditorService {

        private final DictionaryTextCorrectionService
        dictionaryTextCorrectionService;

        private final TurkishNormalizationService
        turkishNormalizationService;

        

    

    private static final Locale TURKISH_LOCALE =
            Locale.forLanguageTag("tr-TR");

    private static final Pattern SENTENCE_START_PATTERN =
            Pattern.compile(
                    "(^|[.!?]\\s+|\\n+)([a-zçğıöşü])",
                    Pattern.UNICODE_CASE
            );

    
    private static final Set<String> STOP_WORDS = Set.of(
            "ve",
            "veya",
            "ile",
            "ama",
            "ancak",
            "fakat",
            "çünkü",
            "için",
            "bir",
            "bu",
            "şu",
            "o",
            "da",
            "de",
            "ki",
            "mi",
            "mı",
            "mu",
            "mü",
            "ise",
            "olarak",
            "sonra",
            "daha"
    );

    private final OllamaChatService ollamaChatService;

    
    public AskResponse spelling(String userInput) {
    String textToCorrect =
            extractTextToCorrect(userInput);

    /*
     * Önce güvenli ayrı-bitişik yazım kuralları uygulanır.
     */
    String normalizedText =
            turkishNormalizationService.normalize(
                    textToCorrect
            );

    /*
     * Sonra klavye kaynaklı yakın kelime hataları düzeltilir.
     */
    String dictionaryCorrectedText =
            dictionaryTextCorrectionService.correctText(
                    normalizedText
            );

    /*
     * Qwen; yazım, noktalama, çekim ve basit dil bilgisi
     * hatalarını tamamlar.
     */
    String prompt =
            buildSpellingPrompt(
                    dictionaryCorrectedText
            );

    String modelOutput =
            ollamaChatService.generateForEditing(prompt);

    String cleanedModelOutput =
            cleanModelOutput(modelOutput);

    if (cleanedModelOutput.isBlank()) {
        cleanedModelOutput =
                dictionaryCorrectedText;
    }

    String finalText =
            applyDeterministicCorrections(
                    cleanedModelOutput
            );

    return createResponse(finalText);
}
   


    public AskResponse rewrite(String userInput) {
    String originalText =
            extractTextToCorrect(userInput);

    String prompt =
            buildConservativeRewritePrompt(originalText);

    String modelOutput =
            ollamaChatService.generateForEditing(prompt);

    String cleanedModelOutput =
            cleanModelOutput(modelOutput);

    if (cleanedModelOutput.isBlank()) {
        return createResponse(
                applyDeterministicCorrections(originalText)
        );
    }

    String finalText =
            applyDeterministicCorrections(
                    cleanedModelOutput
            );

    return createResponse(finalText);
}
    private AskResponse createResponse(String correctedText) {
        return AskResponse.builder()
                .answer(correctedText)
                .sources(List.of())
                .build();
    }

    private String buildSpellingPrompt(String text) {
    return """
            Sen yalnızca Türkçe yazım ve dil bilgisi düzeltme motorusun.

            Görevin aşağıdaki metni yazım, imla, noktalama,
            büyük-küçük harf ve temel dil bilgisi kurallarına göre düzeltmektir.

            ÇIKTI KURALLARI:
            - Yalnızca düzeltilmiş nihai metni yaz.
            - Açıklama yazma.
            - "Metninizi düzelttim" yazma.
            - "Düzeltilmiş metin" yazma.
            - "Düzeltmelerin özeti" yazma.
            - Maddeleme yapma.
            - Markdown kullanma.
            - Metni tırnak içine alma.
            - Başına veya sonuna yorum ekleme.

            DÜZELTME KURALLARI:
            - Yazım yanlışlarını düzelt.
            - Noktalama işaretlerini düzelt.
            - Büyük ve küçük harf kullanımını düzelt.
            - Ayrı ve bitişik yazılan kelimeleri düzelt.
            - Türkçe karakter hatalarını düzelt.
            - Klavye kaynaklı harf hatalarını düzelt.
            - Konuşma dili biçimlerini standart Türkçeye çevir.
            - Özne-yüklem ve kişi uyumsuzluklarını düzelt.
            - Zaman ve kip uyumsuzluklarını düzelt.
            - Gereksiz kelime tekrarlarını kaldır.
            - Metnin temel anlamını değiştirme.
            - Yeni bilgi ekleme.
            - Belirsiz bilgileri tahmin ederek tamamlama.
            - Metnin tonunu mümkün olduğunca koru.
            - Emin olmadığın değişikliği yapma.

            METİN:
            <metin>
            %s
            </metin>

            YALNIZCA DÜZELTİLMİŞ METİN:
            """.formatted(text);
}

    
    private String cleanModelOutput(String modelOutput) {
    if (modelOutput == null || modelOutput.isBlank()) {
        return "";
    }

    String cleaned = modelOutput.trim();

    
    cleaned = cleaned.replaceFirst(
            "(?isu)^.*?(?:düzeltilmiş metin|düzenlenmiş metin)\\s*:\\s*",
            ""
    );

    cleaned = cleaned.replaceFirst(
            "(?isu)^metninizi.*?düzelttim.*?:\\s*",
            ""
    );

    cleaned = cleaned.replaceFirst(
            "(?isu)^aşağıda.*?düzeltilmiş.*?metin.*?:\\s*",
            ""
    );

    cleaned = cleaned.replaceFirst(
            "(?isu)^işte.*?düzeltilmiş.*?metin.*?:\\s*",
            ""
    );

   
    cleaned = cleaned.replaceFirst(
            "(?isu)\\s*---+\\s*.*$",
            ""
    );

    cleaned = cleaned.replaceFirst(
            "(?isu)\\s*\\*{0,2}düzeltmelerin özeti\\*{0,2}\\s*:.*$",
            ""
    );

    cleaned = cleaned.replaceFirst(
            "(?isu)\\s*\\*{0,2}yapılan değişiklikler\\*{0,2}\\s*:.*$",
            ""
    );

    cleaned = cleaned.replaceFirst(
            "(?isu)\\s*\\*{0,2}açıklama\\*{0,2}\\s*:.*$",
            ""
    );

    
    cleaned = cleaned
            .replaceFirst("(?s)^```(?:text|markdown)?\\s*", "")
            .replaceFirst("(?s)\\s*```$", "")
            .trim();

    
    if (cleaned.length() >= 2
            && cleaned.startsWith("\"")
            && cleaned.endsWith("\"")) {

        cleaned = cleaned.substring(
                1,
                cleaned.length() - 1
        ).trim();
    }

   
    cleaned = cleaned.replace("**", "");

    return cleaned.trim();
}

    
    private String applyDeterministicCorrections(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String corrected = text;

        corrected = corrected
                .replace('\u00A0', ' ')
                .replaceAll("[ \\t]+", " ")
                .replaceAll(" *\\n *", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();

        
        corrected = corrected.replaceAll(
                "\\s+([,.;:!?])",
                "$1"
        );

       
        corrected = corrected.replaceAll(
                "([,;:])(?=\\S)",
                "$1 "
        );

       
        corrected = corrected.replaceAll(
                "([.!?])(?=[\\p{L}\\p{N}])",
                "$1 "
        );

        
        corrected = corrected
                .replaceAll("\\(\\s+", "(")
                .replaceAll("\\s+\\)", ")");

        corrected =
                capitalizeSentenceStarts(corrected);

        corrected =
                ensureTerminalPunctuation(corrected);

        return corrected.trim();
    }

    private String capitalizeSentenceStarts(String text) {
        Matcher matcher =
                SENTENCE_START_PATTERN.matcher(text);

        StringBuffer result =
                new StringBuffer();

        while (matcher.find()) {
            String prefix =
                    matcher.group(1);

            String firstLetter =
                    matcher.group(2);

            String uppercaseLetter =
                    firstLetter.toUpperCase(TURKISH_LOCALE);

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(
                            prefix + uppercaseLetter
                    )
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }

    private String ensureTerminalPunctuation(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        String trimmed =
                text.trim();

        char lastCharacter =
                trimmed.charAt(trimmed.length() - 1);

        if (lastCharacter == '.'
                || lastCharacter == '!'
                || lastCharacter == '?'
                || lastCharacter == ':'
                || lastCharacter == ';') {

            return trimmed;
        }

        return trimmed + ".";
    }

   
    private String extractTextToCorrect(String userInput) {
        if (userInput == null || userInput.isBlank()) {
            throw new RuntimeException(
                    "Düzeltilecek metin boş olamaz."
            );
        }

        String cleaned =
                userInput;


        cleaned = removeInstruction(
            cleaned,
            "bu metni yazım kuralları ve noktalama işaretleri kurallarına göre düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "bu metni yazım ve noktalama kurallarına göre düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "bu metni düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "bu yazıyı düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "bu metni düzenle"
        );

        cleaned = removeInstruction(
                cleaned,
                "bu yazıyı düzenle"
        );
                


        cleaned = removeInstruction(
                cleaned,
                "bu metni imla ve yazım kurallarına göre düzenle"
        );

        cleaned = removeInstruction(
                cleaned,
                "bu metni imla ve yazım kurallarına göre düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "metni imla ve yazım kurallarına göre düzenle"
        );

        cleaned = removeInstruction(
                cleaned,
                "metni imla ve yazım kurallarına göre düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "yazım hatalarını düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "yazım hatasını düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "noktalama hatalarını düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "noktalama hatasını düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "anlatım bozukluğunu düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "anlatım bozukluklarını düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "anlatım bozukluğunu gider"
        );

        cleaned = removeInstruction(
                cleaned,
                "anlatım bozukluklarını gider"
        );

        cleaned = removeInstruction(
                cleaned,
                "daha akıcı hâle getir"
        );

        cleaned = removeInstruction(
                cleaned,
                "daha akıcı hale getir"
        );

        cleaned = removeInstruction(
                cleaned,
                "metni düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "metni düzenle"
        );

        cleaned = removeInstruction(
                cleaned,
                "yazıyı düzelt"
        );

        cleaned = removeInstruction(
                cleaned,
                "yazıyı düzenle"
        );

        cleaned = cleaned.trim();

        if (cleaned.isBlank()) {
            throw new RuntimeException(
                    "Düzeltilecek metin bulunamadı."
            );
        }

        return cleaned;
    }

    private String removeInstruction(
            String text,
            String instruction
    ) {
        return text.replaceAll(
                "(?iu)"
                        + Pattern.quote(instruction)
                        + "[.!?]?",
                ""
        );
    }

    private String buildConservativeRewritePrompt(
            String originalText
    ) {
        return """
                Sen yalnızca Türkçe metin düzeltme motorusun.

            Aşağıdaki metindeki yazım, imla, noktalama ve anlatım
            bozukluklarını düzelt.

            ÇIKTI KURALLARI:
            - Yalnızca düzeltilmiş nihai metni yaz.
            - Metinden önce hiçbir açıklama yazma.
            - Metinden sonra hiçbir açıklama yazma.
            - "Metninizi düzelttim" yazma.
            - "Düzeltilmiş metin" yazma.
            - "Düzeltmelerin özeti" yazma.
            - Yaptığın değişiklikleri açıklama.
            - Öneri veya değerlendirme ekleme.
            - Başlık ekleme.
            - Madde işareti kullanma.
            - Markdown kullanma.
            - Yıldız işareti kullanma.
            - Metni tırnak işaretleri içine alma.
            - Ayırıcı çizgi kullanma.
            - Kullanıcıya hitap etme.
            - Soru sorma.
            - Yalnızca nihai metni döndür.

            DÜZELTME KURALLARI:
            - Yazım yanlışlarını düzelt.
            - Noktalama işaretlerini düzelt.
            - Büyük ve küçük harf kullanımını düzelt.
            - Ayrı ve bitişik yazılan kelimeleri düzelt.
            - Gereksiz kelime tekrarlarını kaldır.
            - Özne-yüklem uyumsuzluklarını düzelt.
            - Zaman ve kişi uyumsuzluklarını düzelt.
            - Anlatım bozukluklarını gider.
            - Metnin temel anlamını değiştirme.
            - Yeni bilgi ekleme.
            - Metinde bulunmayan örnekler ekleme.
            - Belirsiz bilgileri tahmin ederek tamamlama.
            - Metnin resmî veya gündelik tonunu mümkün olduğunca koru.

            Yanlış çıktı örneği:
            Metninizi düzelttim:
            "Düzeltilmiş metin burada."
            Düzeltmelerin Özeti: Bazı hatalar düzeltildi.

            Doğru çıktı örneği:
            Düzeltilmiş metin burada.

            ORİJİNAL METİN:
            <metin>
            %s
            </metin>

            YALNIZCA DÜZELTİLMİŞ NİHAİ METİN:
            """.formatted(originalText);
    }
}