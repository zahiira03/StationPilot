package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.shopitem.ShopItemCreateDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemResponseDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemUpdateDTO;
import com.aza.stationmanagement.dto.shopitem.StockAdjustmentDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface ShopItemService {
    ShopItemResponseDTO create(ShopItemCreateDTO requestDTO);
    ShopItemResponseDTO findById(Long shopItemId);
    Page<ShopItemResponseDTO> findAllByStation(Long stationId, Pageable pageable);
    Page<ShopItemResponseDTO> findLowStockByStation(Long stationId, Pageable pageable);
    ShopItemResponseDTO update(Long shopItemId, ShopItemUpdateDTO requestDTO);
    ShopItemResponseDTO adjustStock(Long shopItemId, StockAdjustmentDTO requestDTO);
    ShopItemResponseDTO uploadImage(
            Long shopItemId,
            MultipartFile file,
            String altText
    );

    ShopItemResponseDTO deleteImage(Long shopItemId);
}
