package com.ibaa.backend.document.render;

public record RenderedPageEntry(
        int pageNumber,
        String imageFileName,
        int width,
        int height
) {
}