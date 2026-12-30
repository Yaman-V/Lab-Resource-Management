package com.lab.resources;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResourceImageStorage {
    private static final int MAX_FILE_SIZE = 5 * 1024 * 1024;
    private final Path uploadDirectory;

    public ResourceImageStorage(@Value("${app.upload-dir:uploads}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return null;
        }

        try {
            byte[] content = image.getBytes();
            if (content.length > MAX_FILE_SIZE) {
                throw new ResourceRequestException("Image must be 5 MB or smaller");
            }
            MediaType mediaType = mediaTypeOf(content);
            String extension = mediaType.equals(MediaType.IMAGE_PNG) ? ".png" : ".jpg";
            String filename = UUID.randomUUID() + extension;
            Files.createDirectories(uploadDirectory);
            Path storedPath = uploadDirectory.resolve(filename);
            try {
                Files.write(storedPath, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            } catch (IOException ex) {
                try {
                    Files.deleteIfExists(storedPath);
                } catch (IOException cleanupException) {
                    ex.addSuppressed(cleanupException);
                }
                throw ex;
            }
            return filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store resource image", ex);
        }
    }

    public Optional<StoredImage> load(String filename) {
        Path path = resolve(filename);
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try {
            MediaType mediaType = filename.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return Optional.of(new StoredImage(Files.readAllBytes(path), mediaType));
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read resource image", ex);
        }
    }

    public void delete(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(filename));
        } catch (IOException ex) {
            throw new IllegalStateException("Could not delete resource image", ex);
        }
    }

    private Path resolve(String filename) {
        Path relativePath = Path.of(filename);
        if (relativePath.isAbsolute() || relativePath.getNameCount() != 1) {
            throw new IllegalArgumentException("Invalid stored resource image path");
        }
        Path path = uploadDirectory.resolve(relativePath).normalize();
        if (!path.startsWith(uploadDirectory) || !uploadDirectory.equals(path.getParent())) {
            throw new IllegalArgumentException("Invalid stored resource image path");
        }
        return path;
    }

    private static MediaType mediaTypeOf(byte[] content) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            if (input != null) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                while (readers.hasNext()) {
                    ImageReader reader = readers.next();
                    try {
                        reader.setInput(input, true, true);
                        String format = reader.getFormatName();
                        reader.getWidth(0);
                        if ("png".equalsIgnoreCase(format)) {
                            return MediaType.IMAGE_PNG;
                        }
                        if ("jpeg".equalsIgnoreCase(format) || "jpg".equalsIgnoreCase(format)) {
                            return MediaType.IMAGE_JPEG;
                        }
                    } finally {
                        reader.dispose();
                    }
                }
            }
        } catch (IOException ex) {
            throw new ResourceRequestException("Image must be a valid JPG or PNG file");
        }
        throw new ResourceRequestException("Image must be a valid JPG or PNG file");
    }

    public record StoredImage(byte[] content, MediaType mediaType) {}
}
