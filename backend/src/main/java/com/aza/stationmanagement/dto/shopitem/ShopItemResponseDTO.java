package com.aza.stationmanagement.dto.shopitem;

import com.aza.stationmanagement.entities.enums.ShopItemCategory;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class ShopItemResponseDTO {
    private Long id;
    private String code;
    private String name;
    private ShopItemCategory category;
    private BigDecimal sellingPrice;
    private int stock;
    private int minimumStock;
    private boolean active;
    private boolean lowStock;
    private String imagePublicId;
    private Long imageVersion;
    private String imageSecureUrl;
    private String imageAltText;
    private Long stationId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
