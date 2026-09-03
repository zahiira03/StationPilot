package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.grade.GradeCreateDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.dto.grade.GradeUpdateDTO;
import com.aza.stationmanagement.entities.Grade;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface GradeMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "tanks", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(target = "deliveryReceipts", ignore = true)
    Grade toEntity(GradeCreateDTO requestDTO);

    @Mapping(target = "tankIds", expression = "java(grade.getTanks().stream().map(com.aza.stationmanagement.entities.Tank::getId).toList())")
    @Mapping(target = "tankCodes", expression = "java(grade.getTanks().stream().map(com.aza.stationmanagement.entities.Tank::getCode).toList())")
    @Mapping(target = "stationId", source = "station.id")
    GradeResponseDTO toResponseDTO(Grade grade);


    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tanks", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(target = "deliveryReceipts", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "name", ignore = true)
    void updateEntity(
            GradeUpdateDTO requestDTO,
            @MappingTarget Grade grade
    );
}
