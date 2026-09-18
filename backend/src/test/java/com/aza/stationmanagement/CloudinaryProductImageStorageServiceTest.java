package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.storage.StoredProductImage;
import com.aza.stationmanagement.exception.InvalidProductImageException;
import com.aza.stationmanagement.exception.ProductImageStorageException;
import com.aza.stationmanagement.service.impl.CloudinaryProductImageStorageService;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class CloudinaryProductImageStorageServiceTest {

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    private CloudinaryProductImageStorageService service;

    @BeforeEach
    void setUp() {
        lenient().when(cloudinary.uploader()).thenReturn(uploader);
        service = new CloudinaryProductImageStorageService(cloudinary);
    }

    @Test
    void uploadsAValidPngAndMapsCloudinaryResponse() throws IOException {
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of(
                "public_id", "stationpilot/products/shop-item-7-test",
                "version", 123456789L,
                "secure_url", "https://res.cloudinary.com/demo/image/upload/product.png"
        ));

        StoredProductImage result = service.upload(7L, pngFile());

        assertEquals("stationpilot/products/shop-item-7-test", result.publicId());
        assertEquals(123456789L, result.version());
        assertEquals("https://res.cloudinary.com/demo/image/upload/product.png", result.secureUrl());
        verify(uploader).upload(any(byte[].class), anyMap());
    }

    @Test
    void rejectsAnEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        assertThrows(InvalidProductImageException.class, () -> service.upload(1L, file));
    }

    @Test
    void rejectsAFileLargerThanTwoMegabytes() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.png", "image/png", new byte[2 * 1024 * 1024 + 1]
        );
        assertThrows(InvalidProductImageException.class, () -> service.upload(1L, file));
    }

    @Test
    void rejectsAnUnsupportedContentType() {
        MockMultipartFile file = new MockMultipartFile("file", "document.pdf", "application/pdf", "%PDF".getBytes());
        assertThrows(InvalidProductImageException.class, () -> service.upload(1L, file));
    }

    @Test
    void rejectsContentThatIsNotAnImage() {
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png", "not-an-image".getBytes());
        assertThrows(InvalidProductImageException.class, () -> service.upload(1L, file));
    }

    @Test
    void wrapsCloudinaryUploadFailures() throws IOException {
        when(uploader.upload(any(byte[].class), anyMap())).thenThrow(new IOException("network error"));
        assertThrows(ProductImageStorageException.class, () -> service.upload(1L, pngFile()));
    }

    @Test
    void deletesAnExistingImage() throws IOException {
        when(uploader.destroy(eq("product-id"), anyMap())).thenReturn(Map.of("result", "ok"));
        service.delete("product-id");
        verify(uploader).destroy(eq("product-id"), anyMap());
    }

    @Test
    void acceptsDeletionWhenTheImageIsAlreadyAbsent() throws IOException {
        when(uploader.destroy(eq("missing-id"), anyMap())).thenReturn(Map.of("result", "not found"));
        service.delete("missing-id");
        verify(uploader).destroy(eq("missing-id"), anyMap());
    }

    @Test
    void doesNotCallCloudinaryForABlankPublicId() throws IOException {
        service.delete(" ");
        verify(uploader, org.mockito.Mockito.never()).destroy(any(), anyMap());
    }

    private MockMultipartFile pngFile() {
        byte[] pngSignature = new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };
        return new MockMultipartFile("file", "product.png", "image/png", pngSignature);
    }
}
