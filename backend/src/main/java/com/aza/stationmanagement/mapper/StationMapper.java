package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.station.StationCreateDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;
import com.aza.stationmanagement.dto.station.StationUpdateDTO;
import com.aza.stationmanagement.entities.Station;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface StationMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tanks", ignore = true)
    @Mapping(target = "appUsers", ignore = true)
    @Mapping(target = "pumps", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    Station toEntity(StationCreateDTO requestDTO);

    @Mapping(
            target = "tankCount",
            expression = "java(station.getTanks() == null ? 0 : station.getTanks().size())"
    )
    @Mapping(
            target = "pumpCount",
            expression = "java(station.getPumps() == null ? 0 : station.getPumps().size())"
    )
    @Mapping(
            target = "userCount",
            expression = "java(station.getAppUsers() == null ? 0 : station.getAppUsers().size())"
    )
    @Mapping(target = "createdByUserId", source = "createdBy.id")
    StationResponseDTO toResponseDTO(Station station);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "name", ignore = true)
    @Mapping(target = "tanks", ignore = true)
    @Mapping(target = "appUsers", ignore = true)
    @Mapping(target = "pumps", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void updateEntity(
            StationUpdateDTO requestDTO,
            @MappingTarget Station station
    );
}
