package com.ibaa.backend.document.render;

import com.ibaa.backend.entity.Document;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfPageRenderingService {

    private static final float DEFAULT_DPI = 200f;

    private final Path pageImagesRoot;

    public PdfPageRenderingService(
            @Value("${ibaa.storage.page-images-dir}")
            String pageImagesDirectory
    ) {
        this.pageImagesRoot = Path.of(pageImagesDirectory)
                .toAbsolutePath()
                .normalize();
    }

    public List<Path> render(Document document) {
        validateDocument(document);

        Path pdfPath = Path.of(document.getFilePath())
                .toAbsolutePath()
                .normalize();

        Path outputDirectory = pageImagesRoot.resolve(
                document.getId().toString()
        );

        try {
            Files.createDirectories(outputDirectory);

            List<Path> renderedPages = new ArrayList<>();

            try (PDDocument pdf = Loader.loadPDF(pdfPath.toFile())) {
                PDFRenderer renderer = new PDFRenderer(pdf);

                for (
                        int pageIndex = 0;
                        pageIndex < pdf.getNumberOfPages();
                        pageIndex++
                ) {
                    BufferedImage image =
                            renderer.renderImageWithDPI(
                                    pageIndex,
                                    DEFAULT_DPI
                            );

                    Path outputFile = outputDirectory.resolve(
                            "page-" + (pageIndex + 1) + ".png"
                    );

                    boolean written = ImageIO.write(
                            image,
                            "png",
                            outputFile.toFile()
                    );

                    if (!written) {
                        throw new RuntimeException(
                                "PNG görüntü yazıcısı bulunamadı."
                        );
                    }

                    renderedPages.add(outputFile);
                    image.flush();
                }
            }

            return renderedPages;

        } catch (Exception e) {
            throw new RuntimeException(
                    "PDF sayfaları render edilemedi: "
                            + document.getFileName(),
                    e
            );
        }
    }

    private void validateDocument(Document document) {
        if (document == null) {
            throw new IllegalArgumentException(
                    "Document boş olamaz."
            );
        }

        if (document.getId() == null) {
            throw new IllegalArgumentException(
                    "Render işlemi için document ID gerekli."
            );
        }

        if (
                document.getFilePath() == null
                        || document.getFilePath().isBlank()
        ) {
            throw new IllegalArgumentException(
                    "Belgenin dosya yolu boş olamaz."
            );
        }

        if (
                document.getFileName() == null
                        || !document.getFileName()
                        .toLowerCase()
                        .endsWith(".pdf")
        ) {
            throw new IllegalArgumentException(
                    "Yalnızca PDF belgeleri render edilebilir."
            );
        }
    }
}