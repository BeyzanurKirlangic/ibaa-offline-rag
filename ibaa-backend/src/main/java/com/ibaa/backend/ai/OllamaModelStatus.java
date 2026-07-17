package com.ibaa.backend.ai;

public record OllamaModelStatus(
        boolean ollamaRunning,
        boolean chatAvailable,
        boolean visionAvailable,
        boolean embeddingAvailable,
        boolean visionEnabled,
        String chatModel,
        String visionModel,
        String embeddingModel,
        String message
) {

    public static OllamaModelStatus ollamaUnavailable(
            String chatModel,
            String visionModel,
            String embeddingModel,
            String message
    ) {
        return new OllamaModelStatus(
                false,
                false,
                false,
                false,
                false,
                chatModel,
                visionModel,
                embeddingModel,
                message
        );
    }
}