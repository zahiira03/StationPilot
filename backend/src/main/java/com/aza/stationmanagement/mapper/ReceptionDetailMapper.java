package com.aza.stationmanagement.mapper;
import com.aza.stationmanagement.dto.delivery.ReceptionDetailResponseDTO;
import com.aza.stationmanagement.entities.ReceptionDetail;
import org.mapstruct.*;
@Mapper(componentModel="spring")
public interface ReceptionDetailMapper {
 @Mapping(target="tankId",source="tank.id") @Mapping(target="tankCode",source="tank.code")
 @Mapping(target="gradeId",source="tank.grade.id") @Mapping(target="gradeName",source="tank.grade.name")
 @Mapping(target="beforeMeasureId",source="beforeMeasure.id") @Mapping(target="afterMeasureId",source="afterMeasure.id")
 ReceptionDetailResponseDTO toResponseDTO(ReceptionDetail detail);
}
