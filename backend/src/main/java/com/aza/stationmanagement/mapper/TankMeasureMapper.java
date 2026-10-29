package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.tankmeasure.TankMeasureResponseDTO;
import com.aza.stationmanagement.entities.TankMeasure;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TankMeasureMapper {
    @Mapping(target = "tankId", source = "tank.id")
    @Mapping(target = "tankCode", source = "tank.code")
    @Mapping(target = "stationId", source = "tank.station.id")
    @Mapping(target = "performedById", source = "performedBy.id")
    @Mapping(target = "invalidatedById", source = "invalidatedBy.id")
    @Mapping(target = "performedByName", expression = "java(measure.getPerformedBy().getFirstName() + \" \" + measure.getPerformedBy().getLastName())")
    TankMeasureResponseDTO toResponseDTO(TankMeasure measure);
}
