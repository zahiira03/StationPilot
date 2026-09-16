package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.sale.SaleResponseDTO;
import com.aza.stationmanagement.entities.Sale;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(
        componentModel = "spring",
        uses = {SaleLineMapper.class, SalePaymentMapper.class}
)
public interface SaleMapper {

    @Mapping(target = "stationId", source = "station.id")
    @Mapping(target = "cashierId", source = "cashier.id")
    @Mapping(target = "cashRegisterSessionId", source = "cashRegisterSession.id")
    @Mapping(target = "fuelTransactionId", source = "fuelTransaction.id")
    @Mapping(target = "unpaidReportedById", source = "unpaidReportedBy.id")
    SaleResponseDTO toResponseDTO(Sale sale);
}
