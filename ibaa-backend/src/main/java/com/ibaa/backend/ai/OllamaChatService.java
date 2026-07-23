package com.ibaa.backend.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ibaa.backend.config.AiModelConfig;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class OllamaChatService {

    private final RestClient restClient;
    private final AiModelConfig aiModelConfig;

    public OllamaChatService(
            RestClient.Builder restClientBuilder,
            AiModelConfig aiModelConfig
    ) {
        this.aiModelConfig = aiModelConfig;

        this.restClient = restClientBuilder
                .baseUrl(aiModelConfig.getOllamaBaseUrl())
                .build();
    }

    /*
     * RAG cevapları için kullanılır.
     */
    public String generate(String prompt) {
        OllamaOptions options = new OllamaOptions(
                aiModelConfig.getChatTemperature(),
                aiModelConfig.getChatTopP(),
                8192,
                512
        );

        return sendRequest(prompt, options);
    }

    /*
     * Türkçe editör işlemleri için kullanılır.
     * Düşük temperature, modelin metni gereksiz yere
     * yeniden yazmasını azaltır.
     */
    public String generateForEditing(String prompt) {
        OllamaOptions options = new OllamaOptions(
                aiModelConfig.getEditorTemperature(),
                aiModelConfig.getEditorTopP(),
                8192,
                512
        );

        return sendRequest(prompt, options);
    }

    private String sendRequest(
            String prompt,
            OllamaOptions options
    ) {
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "Ollama promptu boş olamaz."
            );
        }

        OllamaChatRequest request =
                new OllamaChatRequest(
                        aiModelConfig.getChatModel(),
                        List.of(
                                new OllamaMessage(
                                        "user",
                                        prompt
                                )
                        ),
                        false,
                        false,
                        "10m",
                        options
                );

        OllamaChatResponse response = restClient
                .post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(OllamaChatResponse.class);

        if (response == null
                || response.message() == null
                || response.message().content() == null
                || response.message().content().isBlank()) {

            throw new RuntimeException(
                    "Ollama modelinden boş cevap alındı: "
                            + aiModelConfig.getChatModel()
            );
        }

        return response.message()
                .content()
                .trim();
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record OllamaChatRequest(
            String model,
            List<OllamaMessage> messages,
            boolean stream,
            boolean think,
            @JsonProperty("keep_alive")
            String keepAlive,
            OllamaOptions options
    ) {
    }

    private record OllamaOptions(
            double temperature,

            @JsonProperty("top_p")
            double topP,

            @JsonProperty("num_ctx")
            int numCtx,

            @JsonProperty("num_predict")
            int numPredict
    ) {
    }

    private record OllamaMessage(
            String role,
            String content
    ) {
    }

    private record OllamaChatResponse(
            String model,
            OllamaMessage message,
            boolean done
    ) {
    }
}