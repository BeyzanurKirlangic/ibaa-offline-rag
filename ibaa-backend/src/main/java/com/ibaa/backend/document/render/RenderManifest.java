package com.ibaa.backend.document.render;

import java.time.LocalDateTime;
import java.util.List;

public record RenderManifest(
        Long documentId,
        String fileName,
        float dpi,
        LocalDateTime renderedAt,
        List<RenderedPageEntry> pages
) {
}