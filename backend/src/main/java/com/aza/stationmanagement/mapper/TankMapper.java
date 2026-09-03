package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.tank.*;
import com.aza.stationmanagement.entities.Tank;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface TankMapper {
    @Mapping(target="id", ignore=true) @Mapping(target="station", ignore=true)
    @Mapping(target="grade", ignore=true) @Mapping(target="currentStock", ignore=true)
    @Mapping(target="stockLevel", ignore=true) @Mapping(target="operationalStatus", ignore=true)
    @Mapping(target="version", ignore=true) @Mapping(target="tankMeasures", ignore=true)
    @Mapping(target="receptionDetails", ignore=true) @Mapping(target="alerts", ignore=true)
    @Mapping(target="nozzles", ignore=true)
    Tank toEntity(TankCreateDTO dto);

    @Mapping(target="stationId", source="station.id")
    @Mapping(target="gradeId", source="grade.id")
    @Mapping(target="gradeCode", source="grade.code")
    @Mapping(target="gradeName", source="grade.name")
    @Mapping(target="sellableStock", expression="java(Math.max(0.0, tank.getCurrentStock() - tank.getMinimumOperationalStock()))")
    TankResponseDTO toResponseDTO(Tank tank);

    @Mapping(target="id", ignore=true) @Mapping(target="station", ignore=true)
    @Mapping(target="grade", ignore=true) @Mapping(target="currentStock", ignore=true)
    @Mapping(target="stockLevel", ignore=true) @Mapping(target="operationalStatus", ignore=true)
    @Mapping(target="version", ignore=true) @Mapping(target="tankMeasures", ignore=true)
    @Mapping(target="receptionDetails", ignore=true) @Mapping(target="alerts", ignore=true)
    @Mapping(target="nozzles", ignore=true)
    void updateEntity(TankUpdateDTO dto, @MappingTarget Tank tank);
}
