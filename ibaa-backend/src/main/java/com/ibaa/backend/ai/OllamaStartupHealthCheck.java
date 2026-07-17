package com.ibaa.backend.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class OllamaStartupHealthCheck {

    private static final Logger log =
            LoggerFactory.getLogger(OllamaStartupHealthCheck.class);

    private final OllamaHealthCheckService healthCheckService;

    public OllamaStartupHealthCheck(
            OllamaHealthCheckService healthCheckService
    ) {
        this.healthCheckService = healthCheckService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void runHealthCheck() {
        OllamaModelStatus status =
                healthCheckService.checkHealth();

        log.info("========================================");
        log.info("IBAA AI HEALTH CHECK");
        log.info("========================================");

        log.info(
                "Ollama               : {}",
                status.ollamaRunning()
                        ? "OK"
                        : "UNAVAILABLE"
        );

        log.info(
                "Chat Model           : {} ({})",
                status.chatAvailable()
                        ? "OK"
                        : "MISSING",
                status.chatModel()
        );

        log.info(
                "Embedding Model      : {} ({})",
                status.embeddingAvailable()
                        ? "OK"
                        : "MISSING",
                status.embeddingModel()
        );

        log.info(
                "Vision Model         : {} ({})",
                status.visionAvailable()
                        ? "OK"
                        : "MISSING",
                status.visionModel()
        );

        log.info(
                "Vision Enabled       : {}",
                status.visionEnabled()
        );

        log.info(
                "Status Message       : {}",
                status.message()
        );

        log.info("========================================");

        if (!status.ollamaRunning()) {
            log.warn(
                    "Ollama çalışmıyor. AI özellikleri şu anda kullanılamaz."
            );
            return;
        }

        if (!status.chatAvailable()) {
            log.warn(
                    "Chat modeli bulunamadı: {}",
                    status.chatModel()
            );
        }

        if (!status.embeddingAvailable()) {
            log.warn(
                    "Embedding modeli bulunamadı: {}",
                    status.embeddingModel()
            );
        }

        if (!status.visionAvailable()) {
            log.warn(
                    "Vision modeli bulunamadı. Sistem text-only RAG modunda çalışacak."
            );
        }
    }
}