package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.shopitem.ShopItemCreateDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemResponseDTO;
import com.aza.stationmanagement.dto.shopitem.ShopItemUpdateDTO;
import com.aza.stationmanagement.entities.ShopItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ShopItemMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "stock", source = "initialStock")
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "imagePublicId", ignore = true)
    @Mapping(target = "imageVersion", ignore = true)
    @Mapping(target = "imageSecureUrl", ignore = true)
    @Mapping(target = "imageAltText", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    ShopItem toEntity(ShopItemCreateDTO requestDTO);

    @Mapping(target = "stationId", source = "station.id")
    @Mapping(
            target = "lowStock",
            expression = "java(shopItem.getStock() <= shopItem.getMinimumStock())"
    )
    ShopItemResponseDTO toResponseDTO(ShopItem shopItem);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "stock", ignore = true)
    @Mapping(target = "imagePublicId", ignore = true)
    @Mapping(target = "imageVersion", ignore = true)
    @Mapping(target = "imageSecureUrl", ignore = true)
    @Mapping(target = "imageAltText", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntity(ShopItemUpdateDTO requestDTO, @MappingTarget ShopItem shopItem);
}
