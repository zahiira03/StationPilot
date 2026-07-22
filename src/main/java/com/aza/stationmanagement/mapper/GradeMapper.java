package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.grade.GradeRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.entities.Grade;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface GradeMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "tank", ignore = true)
    @Mapping(target = "nozzles", ignore = true)
    @Mapping(target = "deliveryReceipts", ignore = true)
    Grade toEntity(GradeRequestDTO requestDTO);

    @Mapping(target = "tankId", source = "tank.id")
    @Mapping(target = "tankCode", source = "tank.code")
    GradeResponseDTO toResponseDTO(Grade grade);


    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tank", ignore = true)
    @Mapping(target = "nozzles", ignore = true)
    @Mapping(target = "deliveryReceipts", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "name", ignore = true)
    void updateEntity(
            GradeRequestDTO requestDTO,
            @MappingTarget Grade grade
    );
}