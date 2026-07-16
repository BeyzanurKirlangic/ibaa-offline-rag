package com.ibaa.backend.config;

public final class AiModelConfig {

    private AiModelConfig() {
    }

    public static final String OLLAMA_BASE_URL =
            "http://localhost:11434";

    public static final String EMBEDDING_MODEL_NAME =
            "nomic-embed-text";

    public static final String CHAT_MODEL_NAME =
            "qwen3.5:9b";
}