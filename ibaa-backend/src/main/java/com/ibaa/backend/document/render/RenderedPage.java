package com.ibaa.backend.document.render;

import java.nio.file.Path;

public record RenderedPage(
        Long documentId,
        int pageNumber,
        Path imagePath,
        int width,
        int height,
        float dpi
) {
}