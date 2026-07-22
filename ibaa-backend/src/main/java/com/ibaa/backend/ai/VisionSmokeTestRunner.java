package com.ibaa.backend.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
public class VisionSmokeTestRunner implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(VisionSmokeTestRunner.class);

    private final OllamaVisionService ollamaVisionService;

    @Value("${ibaa.ai.vision.smoke-test.enabled:false}")
    private boolean smokeTestEnabled;

    @Value("${ibaa.ai.vision.smoke-test.image-path:}")
    private String imagePath;

    public VisionSmokeTestRunner(
            OllamaVisionService ollamaVisionService
    ) {
        this.ollamaVisionService = ollamaVisionService;
    }

    @Override
    public void run(String... args) {

        if (!smokeTestEnabled) {
            return;
        }

        if (imagePath == null || imagePath.isBlank()) {
            log.error(
                    "Vision smoke test çalıştırılamadı: görsel yolu belirtilmemiş."
            );
            return;
        }

        try {
            Path path = Path.of(imagePath)
                    .toAbsolutePath()
                    .normalize();

            log.info("========================================");
            log.info("VISION SMOKE TEST BAŞLADI");
            log.info("Görsel: {}", path);
            log.info("========================================");

            String response =
                    ollamaVisionService.analyzePage(path);

            log.info("========================================");
            log.info("VISION SMOKE TEST BAŞARILI");
            log.info("MODEL CEVABI:");
            log.info("\n{}", response);
            log.info("========================================");

        } catch (Exception exception) {

            log.error(
                    "VISION SMOKE TEST BAŞARISIZ",
                    exception
            );
        }
    }
}