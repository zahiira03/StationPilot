package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.pump.PumpCreateDTO;
import com.aza.stationmanagement.dto.pump.PumpResponseDTO;
import com.aza.stationmanagement.dto.pump.PumpSummaryResponseDTO;
import com.aza.stationmanagement.dto.pump.PumpUpdateDTO;
import com.aza.stationmanagement.entities.Pump;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PumpMapper {


    @Mapping(target = "id", ignore = true)
    @Mapping(target = "totalDispensedVolume", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(target="pumpStatus",ignore = true)
    Pump toEntity(PumpCreateDTO requestDTO);


    @Mapping(source = "station.id", target = "stationId")
    @Mapping(source = "station.code", target = "stationCode")
    @Mapping(source = "station.name", target = "stationName")
    PumpResponseDTO toResponseDTO(Pump pump);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "totalDispensedVolume", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(target = "pumpStatus", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "serialNumber", ignore = true)
    @Mapping(target = "islandCode", ignore = true)
    void updateEntity(PumpUpdateDTO requestDTO, @MappingTarget Pump pump);

    PumpSummaryResponseDTO toSummaryResponseDTO(Pump pump);
}