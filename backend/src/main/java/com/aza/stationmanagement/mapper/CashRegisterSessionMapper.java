package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.cashregistersession.CashRegisterSessionResponseDTO;
import com.aza.stationmanagement.entities.CashRegisterSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CashRegisterSessionMapper {

    @Mapping(target = "stationId", source = "station.id")
    @Mapping(target = "cashierId", source = "cashier.id")
    CashRegisterSessionResponseDTO toResponseDTO(CashRegisterSession session);
}
