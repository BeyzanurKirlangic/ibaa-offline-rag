package com.ibaa.backend.rag.embedding;

import com.ibaa.backend.config.AiModelConfig;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import dev.langchain4j.store.embedding.filter.Filter;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

@Service
public class VectorStoreService {

    private final Path vectorStorePath =
            Path.of("./data/vectors/vector-store.json");

    private final EmbeddingModel embeddingModel;

    private InMemoryEmbeddingStore<TextSegment> embeddingStore;

    public VectorStoreService(
            AiModelConfig aiModelConfig
    ) {
        this.embeddingModel = OllamaEmbeddingModel.builder()
                .baseUrl(aiModelConfig.getOllamaBaseUrl())
                .modelName(aiModelConfig.getEmbeddingModel())
                .timeout(
                        Duration.ofSeconds(
                                aiModelConfig.getTimeoutSeconds()
                        )
                )
                .build();

        this.embeddingStore = loadOrCreateStore();
    }

    public synchronized void addSegments(
            List<TextSegment> segments
    ) {
        if (segments == null || segments.isEmpty()) {
            return;
        }

        List<Embedding> embeddings =
                embeddingModel
                        .embedAll(segments)
                        .content();

        embeddingStore.addAll(
                embeddings,
                segments
        );

        saveStore();
    }

    public synchronized void removeDocumentSegments(
            Long documentId
    ) {
        if (documentId == null) {
            throw new IllegalArgumentException(
                    "Belge ID boş olamaz"
            );
        }

        try {
            Filter documentFilter =
                    metadataKey("documentId")
                            .isEqualTo(
                                    documentId.toString()
                            );

            embeddingStore.removeAll(
                    documentFilter
            );

            saveStore();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Belgeye ait vektörler silinemedi: "
                            + e.getMessage(),
                    e
            );
        }
    }

    public InMemoryEmbeddingStore<TextSegment>
    getEmbeddingStore() {
        return embeddingStore;
    }

    public EmbeddingModel getEmbeddingModel() {
        return embeddingModel;
    }

    private InMemoryEmbeddingStore<TextSegment>
    loadOrCreateStore() {
        try {
            Files.createDirectories(
                    vectorStorePath.getParent()
            );

            if (Files.exists(vectorStorePath)) {
                return InMemoryEmbeddingStore
                        .fromFile(vectorStorePath);
            }

            return new InMemoryEmbeddingStore<>();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Vector store yüklenemedi: "
                            + e.getMessage(),
                    e
            );
        }
    }

    private void saveStore() {
        try {
            Files.createDirectories(
                    vectorStorePath.getParent()
            );

            embeddingStore.serializeToFile(
                    vectorStorePath
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "Vector store kaydedilemedi: "
                            + e.getMessage(),
                    e
            );
        }
    }
}