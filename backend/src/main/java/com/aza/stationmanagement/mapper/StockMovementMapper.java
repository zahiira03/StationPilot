package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import com.aza.stationmanagement.entities.StockMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface StockMovementMapper {

    @Mapping(target = "shopItemId", source = "shopItem.id")
    @Mapping(target = "tankId", source = "tank.id")
    @Mapping(target = "stationId", source = "station.id")
    @Mapping(target = "performedByUserId", source = "performedBy.id")
    StockMovementResponseDTO toResponseDTO(StockMovement movement);
}
