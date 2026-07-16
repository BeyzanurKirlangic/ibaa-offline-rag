package com.ibaa.backend.document.chunk;

import com.ibaa.backend.document.parser.ParsedPage;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SemanticChunkService {

    private static final int MAX_CHUNK_LENGTH = 1100;
    private static final int MIN_CHUNK_LENGTH = 150;

    public List<TextSegment> createSegments(List<ParsedPage> pages) {
        List<TextSegment> segments = new ArrayList<>();

        for (ParsedPage page : pages) {
            List<String> chunks = splitPageText(page.getText());

            for (int i = 0; i < chunks.size(); i++) {
                Metadata metadata = new Metadata();
                metadata.put("documentId", page.getDocumentId().toString());
                metadata.put("fileName", page.getFileName());
                metadata.put("pageNumber", String.valueOf(page.getPageNumber()));
                metadata.put("chunkIndex", String.valueOf(i));

                segments.add(TextSegment.from(chunks.get(i), metadata));
            }
        }

        return segments;
    }

    private List<String> splitPageText(String text) {
        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        String cleaned = normalizeText(text);

        List<String> blocks = splitIntoLogicalBlocks(cleaned);

        StringBuilder currentChunk = new StringBuilder();

        for (String block : blocks) {
            if (block.isBlank()) {
                continue;
            }

            boolean isHeading = isLikelyHeading(block);

            if (isHeading && currentChunk.length() >= MIN_CHUNK_LENGTH) {
                addChunk(chunks, currentChunk.toString());
                currentChunk.setLength(0);
            }

            if (currentChunk.length() + block.length() > MAX_CHUNK_LENGTH) {
                addChunk(chunks, currentChunk.toString());
                currentChunk.setLength(0);
            }

            if (currentChunk.length() > 0) {
                currentChunk.append(" ");
            }

            currentChunk.append(block);
        }

        addChunk(chunks, currentChunk.toString());

        return chunks;
    }

    private String normalizeText(String text) {
        return text
                .replace("\u0000", "")
                .replace("\r", "\n")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private List<String> splitIntoLogicalBlocks(String text) {
        List<String> blocks = new ArrayList<>();

        String[] rawBlocks = text.split("\\n\\s*\\n");

        for (String rawBlock : rawBlocks) {
            String block = rawBlock.replaceAll("\\s+", " ").trim();

            if (!block.isBlank()) {
                blocks.add(block);
            }
        }

        return blocks;
    }

    private boolean isLikelyHeading(String text) {
        String cleaned = text.trim();

        if (cleaned.length() > 90) {
            return false;
        }

        boolean hasLowercase = cleaned.matches(".*[a-zçğıöşü].*");
        boolean mostlyUppercase = cleaned.equals(cleaned.toUpperCase());

        return mostlyUppercase && !hasLowercase;
    }

    private void addChunk(List<String> chunks, String chunk) {
        String cleaned = chunk == null ? "" : chunk.trim();

        if (cleaned.isBlank()) {
            return;
        }

        if (cleaned.length() < MIN_CHUNK_LENGTH && !chunks.isEmpty()) {
            int lastIndex = chunks.size() - 1;
            chunks.set(lastIndex, (chunks.get(lastIndex) + " " + cleaned).trim());
            return;
        }

        chunks.add(cleaned);
    }
}