package com.aza.stationmanagement.dto.storage;

public record StoredProductImage(
        String publicId,
        Long version,
        String secureUrl
) {
}