package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.sale.SaleLineResponseDTO;
import com.aza.stationmanagement.entities.SaleLine;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SaleLineMapper {

    @Mapping(target = "shopItemId", source = "shopItem.id")
    SaleLineResponseDTO toResponseDTO(SaleLine saleLine);
}
