package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.nozzle.NozzleRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;
import com.aza.stationmanagement.entities.Nozzle;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NozzleMapper {

    // RequestDTO -> Entity
    // On ignore pump et grade car on les récupère dans le service avec pumpId et gradeId
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "pump", ignore = true)
    @Mapping(target = "grade", ignore = true)
    @Mapping(target = "totalDispensedVolume", ignore = true)
    @Mapping(target = "lastMaintenanceDate", ignore = true)
    Nozzle toEntity(NozzleRequestDTO requestDTO);

    // Entity -> ResponseDTO
    // On aplatit Pump et Grade pour éviter de retourner les objets complets
    @Mapping(target = "pumpId", source = "pump.id")
    @Mapping(target = "pumpCode", source = "pump.code")
    @Mapping(target = "gradeId", source = "grade.id")
    @Mapping(target = "gradeName", source = "grade.name")
    @Mapping(target = "gradePricePerLiter", source = "grade.pricePerLiter")
    NozzleResponseDTO toResponseDTO(Nozzle nozzle);
}