package com.ibaa.backend.document.render;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibaa.backend.entity.Document;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class PdfPageRenderingService {

    private static final float DEFAULT_DPI = 200f;
    private static final String MANIFEST_FILE_NAME =
            "render-manifest.json";

    private final Path pageImagesRoot;
    private final ObjectMapper objectMapper;

    public PdfPageRenderingService(
            @Value("${ibaa.storage.page-images-dir}")
            String pageImagesDirectory,
            ObjectMapper objectMapper
    ) {
        this.pageImagesRoot = Path.of(pageImagesDirectory)
                .toAbsolutePath()
                .normalize();

        this.objectMapper = objectMapper;
    }

    public synchronized List<RenderedPage> render(
            Document document
    ) {
        validateDocument(document);

        Path pdfPath = Path.of(document.getFilePath())
                .toAbsolutePath()
                .normalize();

        Path finalDirectory = pageImagesRoot.resolve(
                document.getId().toString()
        );

        String operationId = UUID.randomUUID().toString();

        Path stagingDirectory = pageImagesRoot.resolve(
                document.getId() + ".tmp-" + operationId
        );

        Path backupDirectory = pageImagesRoot.resolve(
                document.getId() + ".backup-" + operationId
        );

        try {
            Files.createDirectories(pageImagesRoot);
            Files.createDirectories(stagingDirectory);

            List<RenderedPageEntry> manifestEntries =
                    renderPages(
                            document,
                            pdfPath,
                            stagingDirectory
                    );

            RenderManifest manifest = new RenderManifest(
                    document.getId(),
                    document.getFileName(),
                    DEFAULT_DPI,
                    LocalDateTime.now(),
                    List.copyOf(manifestEntries)
            );

            writeManifest(
                    stagingDirectory,
                    manifest
            );

            promoteStagingDirectory(
                    stagingDirectory,
                    finalDirectory,
                    backupDirectory
            );

            return createRenderedPages(
                    document.getId(),
                    finalDirectory,
                    manifestEntries
            );

        } catch (Exception e) {
            restoreBackupIfNecessary(
                    finalDirectory,
                    backupDirectory
            );

            throw new RuntimeException(
                    "PDF sayfaları render edilemedi: "
                            + document.getFileName(),
                    e
            );

        } finally {
            deleteDirectoryQuietly(stagingDirectory);
            deleteDirectoryQuietly(backupDirectory);
        }
    }

    private List<RenderedPageEntry> renderPages(
            Document document,
            Path pdfPath,
            Path stagingDirectory
    ) throws IOException {

        List<RenderedPageEntry> entries =
                new ArrayList<>();

        try (PDDocument pdf =
                     Loader.loadPDF(pdfPath.toFile())) {

            PDFRenderer renderer =
                    new PDFRenderer(pdf);

            for (
                    int pageIndex = 0;
                    pageIndex < pdf.getNumberOfPages();
                    pageIndex++
            ) {
                int pageNumber = pageIndex + 1;

                BufferedImage image = null;

                try {
                    image = renderer.renderImageWithDPI(
                            pageIndex,
                            DEFAULT_DPI
                    );

                    String imageFileName =
                            "page-" + pageNumber + ".png";

                    Path outputFile =
                            stagingDirectory.resolve(
                                    imageFileName
                            );

                    boolean written = ImageIO.write(
                            image,
                            "png",
                            outputFile.toFile()
                    );

                    if (!written) {
                        throw new IOException(
                                "PNG görüntü yazıcısı bulunamadı. "
                                        + "Sayfa: "
                                        + pageNumber
                        );
                    }

                    entries.add(
                            new RenderedPageEntry(
                                    pageNumber,
                                    imageFileName,
                                    image.getWidth(),
                                    image.getHeight()
                            )
                    );

                } finally {
                    if (image != null) {
                        image.flush();
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            throw new IOException(
                    "PDF içerisinde render edilebilir sayfa bulunamadı: "
                            + document.getFileName()
            );
        }

        return entries;
    }

    private void writeManifest(
            Path stagingDirectory,
            RenderManifest manifest
    ) throws IOException {

        Path manifestPath = stagingDirectory.resolve(
                MANIFEST_FILE_NAME
        );

        objectMapper
                .writerWithDefaultPrettyPrinter()
                .writeValue(
                        manifestPath.toFile(),
                        manifest
                );
    }

    private void promoteStagingDirectory(
            Path stagingDirectory,
            Path finalDirectory,
            Path backupDirectory
    ) throws IOException {

        boolean existingDirectoryMoved = false;

        try {
            if (Files.exists(finalDirectory)) {
                moveDirectory(
                        finalDirectory,
                        backupDirectory
                );

                existingDirectoryMoved = true;
            }

            moveDirectory(
                    stagingDirectory,
                    finalDirectory
            );

            if (existingDirectoryMoved) {
                deleteDirectory(backupDirectory);
            }

        } catch (Exception e) {
            if (
                    existingDirectoryMoved
                            && !Files.exists(finalDirectory)
                            && Files.exists(backupDirectory)
            ) {
                moveDirectory(
                        backupDirectory,
                        finalDirectory
                );
            }

            throw e;
        }
    }

    private void moveDirectory(
            Path source,
            Path target
    ) throws IOException {

        try {
            Files.move(
                    source,
                    target,
                    StandardCopyOption.ATOMIC_MOVE
            );

        } catch (AtomicMoveNotSupportedException e) {
            Files.move(
                    source,
                    target
            );
        }
    }

    private List<RenderedPage> createRenderedPages(
            Long documentId,
            Path finalDirectory,
            List<RenderedPageEntry> entries
    ) {
        return entries.stream()
                .map(entry -> new RenderedPage(
                        documentId,
                        entry.pageNumber(),
                        finalDirectory.resolve(
                                entry.imageFileName()
                        ),
                        entry.width(),
                        entry.height(),
                        DEFAULT_DPI
                ))
                .toList();
    }

    private void restoreBackupIfNecessary(
            Path finalDirectory,
            Path backupDirectory
    ) {
        try {
            if (
                    !Files.exists(finalDirectory)
                            && Files.exists(backupDirectory)
            ) {
                moveDirectory(
                        backupDirectory,
                        finalDirectory
                );
            }

        } catch (Exception ignored) {
            // Asıl render hatasını gizlememek için burada
            // ikinci bir exception fırlatılmıyor.
        }
    }

    private void validateDocument(
            Document document
    ) {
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

        Path filePath = Path.of(
                document.getFilePath()
        );

        if (
                !Files.exists(filePath)
                        || !Files.isRegularFile(filePath)
        ) {
            throw new IllegalArgumentException(
                    "PDF dosyası bulunamadı: "
                            + filePath
            );
        }

        if (
                document.getFileName() == null
                        || !document.getFileName()
                        .toLowerCase(Locale.ROOT)
                        .endsWith(".pdf")
        ) {
            throw new IllegalArgumentException(
                    "Yalnızca PDF belgeleri render edilebilir."
            );
        }
    }

    private void deleteDirectoryQuietly(
            Path directory
    ) {
        try {
            deleteDirectory(directory);
        } catch (Exception ignored) {
            // Geçici klasör temizleme hatası ana işlemi bozmaz.
        }
    }

    private void deleteDirectory(
            Path directory
    ) throws IOException {

        if (
                directory == null
                        || !Files.exists(directory)
        ) {
            return;
        }

        try (Stream<Path> paths = Files.walk(directory)) {
            List<Path> pathsToDelete = paths
                    .sorted(Comparator.reverseOrder())
                    .toList();

            for (Path path : pathsToDelete) {
                Files.deleteIfExists(path);
            }
        }
    }
}