package com.ibaa.backend.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibaa.backend.config.AiModelConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

@Service
public class OllamaVisionService {

    private static final Logger log =
            LoggerFactory.getLogger(OllamaVisionService.class);

    private static final String PAGE_ANALYSIS_PROMPT = """
            Bu görsel bir PDF sayfasıdır.

            Sayfadaki görsel olarak anlamlı bilgileri Türkçe ve açık şekilde analiz et.

            Özellikle şunları belirle:
            - tablo ve tablodaki önemli veriler,
            - grafik ve grafik sonuçları,
            - şema, diyagram veya süreç akışları,
            - ekran görüntüleri,
            - metin çıkarımı sırasında kaybolabilecek görsel bilgiler.

            Yalnızca sayfada gerçekten görülen bilgileri yaz.
            Bilgi uydurma.
            Normal paragraf metnini gereksiz yere tekrar etme.
            Sonucu kısa ama RAG sistemi tarafından kullanılabilecek kadar açıklayıcı yaz.
            """;

    private final RestClient restClient;
    private final AiModelConfig aiModelConfig;

    public OllamaVisionService(
            RestClient.Builder restClientBuilder,
            AiModelConfig aiModelConfig
    ) {
        this.aiModelConfig = aiModelConfig;

        this.restClient = restClientBuilder
                .baseUrl(aiModelConfig.getOllamaBaseUrl())
                .build();
    }

    public String analyzePage(Path imagePath) {

        validateImage(imagePath);

        if (!aiModelConfig.isVisionEnabled()) {
            throw new IllegalStateException(
                    "Vision özelliği yapılandırmada devre dışı."
            );
        }

        String base64Image = encodeImage(imagePath);

        RuntimeException lastException = null;

        int maximumAttempts =
                Math.max(1, aiModelConfig.getVisionMaxRetries() + 1);

        for (int attempt = 1; attempt <= maximumAttempts; attempt++) {

            try {
                log.info(
                        "Vision analizi başlatıldı. image={}, model={}, attempt={}/{}",
                        imagePath.getFileName(),
                        aiModelConfig.getVisionModel(),
                        attempt,
                        maximumAttempts
                );

                String result = sendRequest(base64Image);

                log.info(
                        "Vision analizi tamamlandı. image={}, responseLength={}",
                        imagePath.getFileName(),
                        result.length()
                );

                return result;

            } catch (RuntimeException exception) {

                lastException = exception;

                log.warn(
                        "Vision analizi başarısız. image={}, attempt={}/{}",
                        imagePath.getFileName(),
                        attempt,
                        maximumAttempts,
                        exception
                );
            }
        }

        throw new RuntimeException(
                "Vision analizi tüm denemelerde başarısız oldu: "
                        + imagePath.getFileName(),
                lastException
        );
    }

    private String sendRequest(String base64Image) {

        OllamaVisionRequest request =
                new OllamaVisionRequest(
                        aiModelConfig.getVisionModel(),
                        List.of(
                                new OllamaVisionMessage(
                                        "user",
                                        PAGE_ANALYSIS_PROMPT,
                                        List.of(base64Image)
                                )
                        ),
                        false,
                        "10m",
                        new OllamaVisionOptions(
                                aiModelConfig.getVisionTemperature(),
                                8192,
                                512
                        )
                );

        OllamaVisionResponse response = restClient
                .post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(OllamaVisionResponse.class);

        if (response == null
                || response.message() == null
                || response.message().content() == null
                || response.message().content().isBlank()) {

            throw new RuntimeException(
                    "Vision modelinden boş cevap alındı: "
                            + aiModelConfig.getVisionModel()
            );
        }

        return response.message()
                .content()
                .trim();
    }

    private String encodeImage(Path imagePath) {

        try {
            byte[] imageBytes = Files.readAllBytes(imagePath);

            return Base64.getEncoder()
                    .encodeToString(imageBytes);

        } catch (IOException exception) {
            throw new RuntimeException(
                    "Sayfa görseli okunamadı: " + imagePath,
                    exception
            );
        }
    }

    private void validateImage(Path imagePath) {

        if (imagePath == null) {
            throw new IllegalArgumentException(
                    "Sayfa görsel yolu boş olamaz."
            );
        }

        if (!Files.exists(imagePath)) {
            throw new IllegalArgumentException(
                    "Sayfa görseli bulunamadı: " + imagePath
            );
        }

        if (!Files.isRegularFile(imagePath)) {
            throw new IllegalArgumentException(
                    "Belirtilen yol geçerli bir dosya değil: " + imagePath
            );
        }

        String fileName = imagePath
                .getFileName()
                .toString()
                .toLowerCase();

        if (!fileName.endsWith(".png")
                && !fileName.endsWith(".jpg")
                && !fileName.endsWith(".jpeg")) {

            throw new IllegalArgumentException(
                    "Desteklenmeyen görsel türü: " + fileName
            );
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record OllamaVisionRequest(
            String model,
            List<OllamaVisionMessage> messages,
            boolean stream,
            @JsonProperty("keep_alive")
            String keepAlive,
            OllamaVisionOptions options
    ) {
    }

    private record OllamaVisionMessage(
            String role,
            String content,
            List<String> images
    ) {
    }

    private record OllamaVisionOptions(
            double temperature,
            @JsonProperty("num_ctx")
            int contextSize,

            @JsonProperty("num_predict")
            int maximumOutputTokens
    ) {
    }

    private record OllamaVisionResponse(
            String model,
            OllamaVisionResponseMessage message,
            boolean done
    ) {
    }

    private record OllamaVisionResponseMessage(
            String role,
            String content
    ) {
    }
}