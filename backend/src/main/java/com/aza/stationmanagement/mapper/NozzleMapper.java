package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.nozzle.NozzleCreateDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleSummaryResponseDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleUpdateDTO;
import com.aza.stationmanagement.entities.Nozzle;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface NozzleMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "pump", ignore = true)
    @Mapping(target = "tank", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "serialNumber", ignore = true)
    @Mapping(target = "nozzleStatus", ignore = true)
    @Mapping(target = "totalDispensedVolume", ignore = true)
    @Mapping(target = "lastMaintenanceDate", ignore = true)
    Nozzle toEntity(NozzleCreateDTO requestDTO);

    @Mapping(target = "pumpId", source = "pump.id")
    @Mapping(target = "pumpCode", source = "pump.code")
    @Mapping(target = "tankId", source = "tank.id")
    @Mapping(target = "tankCode", source = "tank.code")
    @Mapping(target = "gradeId", source = "tank.grade.id")
    @Mapping(target = "gradeName", source = "tank.grade.name")
    @Mapping(target = "gradePricePerLiter", source = "tank.grade.pricePerLiter")
    NozzleResponseDTO toResponseDTO(Nozzle nozzle);

    @Mapping(target = "tankId", source = "tank.id")
    @Mapping(target = "tankCode", source = "tank.code")
    @Mapping(target = "gradeId", source = "tank.grade.id")
    @Mapping(target = "gradeName", source = "tank.grade.name")
    NozzleSummaryResponseDTO toSummaryResponseDTO(Nozzle nozzle);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "pump", ignore = true)
    @Mapping(target = "tank", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "serialNumber", ignore = true)
    @Mapping(target = "nozzleStatus", ignore = true)
    @Mapping(target = "totalDispensedVolume", ignore = true)
    @Mapping(target = "lastMaintenanceDate", ignore = true)
    void updateEntity(
            NozzleUpdateDTO requestDTO,
            @MappingTarget Nozzle nozzle
    );
}
