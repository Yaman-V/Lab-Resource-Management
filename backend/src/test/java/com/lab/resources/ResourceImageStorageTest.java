package com.lab.resources;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

class ResourceImageStorageTest {
    @TempDir
    Path uploadDirectory;

    @Test
    void storesByDetectedImageFormatAndLoadsThenDeletesImage() throws IOException {
        ResourceImageStorage storage = new ResourceImageStorage(uploadDirectory.toString());
        byte[] content = pngImage();

        String filename = storage.store(new MockMultipartFile(
                "image", "not-the-real-extension.jpg", "image/jpeg", content));

        assertTrue(filename.endsWith(".png"));
        ResourceImageStorage.StoredImage loaded = storage.load(filename).orElseThrow();
        assertArrayEquals(content, loaded.content());
        assertEquals(MediaType.IMAGE_PNG, loaded.mediaType());

        storage.delete(filename);
        org.junit.jupiter.api.Assertions.assertTrue(storage.load(filename).isEmpty());
    }

    @Test
    void rejectsNonImageFilesEvenWhenTheyClaimToBePng() {
        ResourceImageStorage storage = new ResourceImageStorage(uploadDirectory.toString());
        MockMultipartFile file =
                new MockMultipartFile("image", "fake.png", "image/png", "not an image".getBytes());

        assertThrows(ResourceRequestException.class, () -> storage.store(file));
    }

    @Test
    void rejectsFilesOverFiveMegabytes() {
        ResourceImageStorage storage = new ResourceImageStorage(uploadDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "image", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(ResourceRequestException.class, () -> storage.store(file));
    }

    @Test
    void rejectsPathsOutsideUploadDirectory() {
        ResourceImageStorage storage = new ResourceImageStorage(uploadDirectory.toString());

        assertThrows(IllegalArgumentException.class, () -> storage.delete("../outside.png"));
        assertThrows(IllegalArgumentException.class, () -> storage.delete("."));
    }

    private static byte[] pngImage() throws IOException {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
