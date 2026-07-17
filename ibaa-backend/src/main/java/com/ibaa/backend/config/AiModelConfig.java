package com.ibaa.backend.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Getter
@Configuration
public class AiModelConfig {

    @Value("${ibaa.ai.ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${ibaa.ai.chat-model}")
    private String chatModel;

    @Value("${ibaa.ai.vision-model}")
    private String visionModel;

    @Value("${ibaa.ai.embedding-model}")
    private String embeddingModel;

    @Value("${ibaa.ai.chat.temperature}")
    private double chatTemperature;

    @Value("${ibaa.ai.chat.top-p}")
    private double chatTopP;

    @Value("${ibaa.ai.editor.temperature}")
    private double editorTemperature;

    @Value("${ibaa.ai.editor.top-p}")
    private double editorTopP;

    @Value("${ibaa.ai.timeout-seconds}")
    private long timeoutSeconds;

    @Value("${ibaa.ai.vision.enabled}")
    private boolean visionEnabled;

    @Value("${ibaa.ai.vision.timeout-seconds}")
    private long visionTimeoutSeconds;

    @Value("${ibaa.ai.vision.max-retries}")
    private int visionMaxRetries;

    @Value("${ibaa.ai.vision.temperature}")
    private double visionTemperature;

    @Value("${ibaa.ai.max-concurrent-generation}")
    private int maxConcurrentGeneration;
}