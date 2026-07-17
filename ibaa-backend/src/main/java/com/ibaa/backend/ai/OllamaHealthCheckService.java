package com.ibaa.backend.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.ibaa.backend.config.AiModelConfig;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Service
public class OllamaHealthCheckService {

    private final RestClient restClient;
    private final AiModelConfig aiModelConfig;

    private volatile OllamaModelStatus currentStatus;

    public OllamaHealthCheckService(
            RestClient.Builder restClientBuilder,
            AiModelConfig aiModelConfig
    ) {
        this.aiModelConfig = aiModelConfig;

        this.restClient = restClientBuilder
                .baseUrl(aiModelConfig.getOllamaBaseUrl())
                .build();

        this.currentStatus = OllamaModelStatus.ollamaUnavailable(
                aiModelConfig.getChatModel(),
                aiModelConfig.getVisionModel(),
                aiModelConfig.getEmbeddingModel(),
                "Ollama henüz kontrol edilmedi."
        );
    }

    public OllamaModelStatus checkHealth() {
        try {
            OllamaTagsResponse response = restClient
                    .get()
                    .uri("/api/tags")
                    .retrieve()
                    .body(OllamaTagsResponse.class);

            List<OllamaModelInfo> models =
                    response != null && response.models() != null
                            ? response.models()
                            : Collections.emptyList();

            boolean chatAvailable =
                    containsModel(models, aiModelConfig.getChatModel());

            boolean visionAvailable =
                    containsModel(models, aiModelConfig.getVisionModel());

            boolean embeddingAvailable =
                    containsModel(models, aiModelConfig.getEmbeddingModel());

            boolean visionEnabled =
                    aiModelConfig.isVisionEnabled()
                            && visionAvailable;

            String message = buildMessage(
                    chatAvailable,
                    visionAvailable,
                    embeddingAvailable,
                    visionEnabled
            );

            currentStatus = new OllamaModelStatus(
                    true,
                    chatAvailable,
                    visionAvailable,
                    embeddingAvailable,
                    visionEnabled,
                    aiModelConfig.getChatModel(),
                    aiModelConfig.getVisionModel(),
                    aiModelConfig.getEmbeddingModel(),
                    message
            );

            return currentStatus;

        } catch (Exception e) {
            currentStatus = OllamaModelStatus.ollamaUnavailable(
                    aiModelConfig.getChatModel(),
                    aiModelConfig.getVisionModel(),
                    aiModelConfig.getEmbeddingModel(),
                    "Ollama bağlantısı kurulamadı: " + e.getMessage()
            );

            return currentStatus;
        }
    }

    public OllamaModelStatus getCurrentStatus() {
        return currentStatus;
    }

    public boolean isOllamaRunning() {
        return currentStatus.ollamaRunning();
    }

    public boolean isChatAvailable() {
        return currentStatus.chatAvailable();
    }

    public boolean isVisionAvailable() {
        return currentStatus.visionAvailable();
    }

    public boolean isEmbeddingAvailable() {
        return currentStatus.embeddingAvailable();
    }

    public boolean isVisionEnabled() {
        return currentStatus.visionEnabled();
    }

    private boolean containsModel(
            List<OllamaModelInfo> models,
            String requiredModel
    ) {
        if (requiredModel == null || requiredModel.isBlank()) {
            return false;
        }

        String normalizedRequiredModel =
                normalizeModelName(requiredModel);

        return models.stream()
                .map(OllamaModelInfo::name)
                .filter(name -> name != null && !name.isBlank())
                .map(this::normalizeModelName)
                .anyMatch(normalizedRequiredModel::equals);
    }

    private String normalizeModelName(String modelName) {
        String normalized =
                modelName.trim().toLowerCase(Locale.ROOT);

        if (!normalized.contains(":")) {
            normalized += ":latest";
        }

        return normalized;
    }

    private String buildMessage(
            boolean chatAvailable,
            boolean visionAvailable,
            boolean embeddingAvailable,
            boolean visionEnabled
    ) {
        if (!chatAvailable || !embeddingAvailable) {
            return "Zorunlu AI modellerinden biri veya birkaçı eksik.";
        }

        if (!visionAvailable) {
            return "Vision modeli bulunamadı. Text-only RAG aktif.";
        }

        if (!visionEnabled) {
            return "Vision modeli mevcut fakat yapılandırmadan devre dışı.";
        }

        return "Tüm AI modelleri kullanıma hazır.";
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OllamaTagsResponse(
            List<OllamaModelInfo> models
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OllamaModelInfo(
            String name
    ) {
    }
}