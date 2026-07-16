package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.pump.PumpRequestDTO;
import com.aza.stationmanagement.dto.pump.PumpResponseDTO;
import com.aza.stationmanagement.entities.Pump;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;


@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PumpMapper {


    @Mapping(target = "id", ignore = true)
    @Mapping(target = "totalDispensedVolume", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(
            target = "pumpStatus",
            source = "pumpStatus",
            defaultValue = "ACTIVE"
    )
    Pump toEntity(PumpRequestDTO requestDTO);


    @Mapping(source = "station.id", target = "stationId")
    @Mapping(source = "station.code", target = "stationCode")
    @Mapping(source = "station.name", target = "stationName")
    PumpResponseDTO toResponseDTO(Pump pump);


}