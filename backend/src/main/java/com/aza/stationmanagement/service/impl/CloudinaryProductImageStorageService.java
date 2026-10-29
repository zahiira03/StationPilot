package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.storage.StoredProductImage;
import com.aza.stationmanagement.exception.InvalidProductImageException;
import com.aza.stationmanagement.exception.ProductImageStorageException;
import com.aza.stationmanagement.service.interfaces.ProductImageStorageService;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryProductImageStorageService implements ProductImageStorageService {

    private static final long MAX_FILE_SIZE = 2L * 1024 * 1024;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final Cloudinary cloudinary;

    @Override
    public StoredProductImage upload(
            Long productId,
            MultipartFile file
    ) {
        validateProductId(productId);
        validateFile(file);

        try {
            byte[] content = file.getBytes();
            validateFileSignature(content);

            String publicId = buildPublicId(productId);

            Map<?, ?> result = cloudinary.uploader().upload(
                    content,
                    ObjectUtils.asMap(
                            "public_id", publicId,
                            "resource_type", "image",
                            "overwrite", false
                    )
            );

            return toUploadResult(result);

        } catch (InvalidProductImageException exception) {
            throw exception;

        } catch (IOException exception) {
            throw new ProductImageStorageException(
                    "Impossible d’enregistrer l’image du produit.",
                    exception
            );
        }
    }

    @Override
    public void delete(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }

        try {
            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "invalidate", true
                    )
            );

            Object deletionResult = result.get("result");

            if (!"ok".equals(deletionResult)
                    && !"not found".equals(deletionResult)) {
                throw new ProductImageStorageException(
                        "Cloudinary n’a pas confirmé la suppression de l’image."
                );
            }

        } catch (IOException exception) {
            throw new ProductImageStorageException(
                    "Impossible de supprimer l’image du produit.",
                    exception
            );
        }
    }

    private void validateProductId(Long productId) {
        if (productId == null || productId <= 0) {
            throw new InvalidProductImageException(
                    "L’identifiant du produit est invalide."
            );
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidProductImageException(
                    "Une image est obligatoire."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new InvalidProductImageException(
                    "L’image dépasse la taille maximale autorisée de 2 Mo."
            );
        }

        String contentType = file.getContentType();

        if (contentType == null
                || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new InvalidProductImageException(
                    "Seules les images JPEG, PNG et WebP sont autorisées."
            );
        }
    }

    private void validateFileSignature(byte[] content) {
        boolean jpeg = isJpeg(content);
        boolean png = isPng(content);
        boolean webp = isWebp(content);

        if (!jpeg && !png && !webp) {
            throw new InvalidProductImageException(
                    "Le contenu du fichier ne correspond pas à une image valide."
            );
        }
    }

    private boolean isJpeg(byte[] content) {
        return content.length >= 3
                && unsigned(content[0]) == 0xFF
                && unsigned(content[1]) == 0xD8
                && unsigned(content[2]) == 0xFF;
    }

    private boolean isPng(byte[] content) {
        int[] signature = {
                0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };

        if (content.length < signature.length) {
            return false;
        }

        for (int index = 0; index < signature.length; index++) {
            if (unsigned(content[index]) != signature[index]) {
                return false;
            }
        }

        return true;
    }

    private boolean isWebp(byte[] content) {
        return content.length >= 12
                && content[0] == 'R'
                && content[1] == 'I'
                && content[2] == 'F'
                && content[3] == 'F'
                && content[8] == 'W'
                && content[9] == 'E'
                && content[10] == 'B'
                && content[11] == 'P';
    }

    private int unsigned(byte value) {
        return Byte.toUnsignedInt(value);
    }

    private String buildPublicId(Long productId) {
        return "stationpilot/products/shop-item-"
                + productId
                + "-"
                + UUID.randomUUID();
    }

    private StoredProductImage toUploadResult(Map<?, ?> result) {
        Object publicId = result.get("public_id");
        Object version = result.get("version");
        Object secureUrl = result.get("secure_url");

        if (publicId == null || version == null || secureUrl == null) {
            throw new ProductImageStorageException(
                    "La réponse reçue de Cloudinary est incomplète."
            );
        }

        return new StoredProductImage(
                publicId.toString(),
                toLong(version),
                secureUrl.toString()
        );
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }

        try {
            return Long.valueOf(value.toString());
        } catch (NumberFormatException exception) {
            throw new ProductImageStorageException(
                    "La version retournée par Cloudinary est invalide.",
                    exception
            );
        }
    }
}