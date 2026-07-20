package com.aza.stationmanagement.mapper;
import com.aza.stationmanagement.dto.TankCreateDto;
import com.aza.stationmanagement.dto.TankResponseDto;
import com.aza.stationmanagement.entities.Tank;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import java.util.Random;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR)

public interface TankMapper {
    @Mapping(source ="grade.name" ,target ="gradeName" )
    TankResponseDto toDto(Tank tank);

    @Mapping(target = "id",ignore = true)
    @Mapping(target ="grade" , ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "station", ignore = true)
    @Mapping(target = "tankMeasures", ignore = true)
    @Mapping(target = "receptionDetails", ignore = true)
    @Mapping(target = "alerts", ignore = true)
    @Mapping(target ="code" , expression = "java(generateTankCode(tankCreateDto))")
    @Mapping(target="currentStock" , constant = "0.0")
    Tank toEntity(TankCreateDto tankCreateDto);


    default String generateTankCode(TankCreateDto tankCreateDto) {
        Random random = new Random();
        int randomcode  = random.nextInt(900)+100;
        String code= tankCreateDto.name() +"-"+ tankCreateDto.capacity() + "-" + randomcode;
        return code;
    }
}
