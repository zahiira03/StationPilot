package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.storage.StoredProductImage;
import org.springframework.web.multipart.MultipartFile;

public interface ProductImageStorageService {
    StoredProductImage upload(Long productId, MultipartFile file);

    void delete(String publicId);
}
