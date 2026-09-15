package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.alert.AlertResponseDTO;
import com.aza.stationmanagement.entities.Alert;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AlertMapper {
    @Mapping(target = "tankId", source = "tank.id")
    @Mapping(target = "tankCode", source = "tank.code")
    @Mapping(target = "stationId", source = "tank.station.id")
    @Mapping(target = "acknowledgedById", source = "acknowledgedBy.id")
    @Mapping(target = "resolvedById", source = "resolvedBy.id")
    @Mapping(target = "investigatedById", source = "investigatedBy.id")
    @Mapping(target = "sourceMeasureId", source = "sourceMeasure.id")
    AlertResponseDTO toResponseDTO(Alert alert);
}
