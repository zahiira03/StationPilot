package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.sale.SalePaymentResponseDTO;
import com.aza.stationmanagement.entities.SalePayment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SalePaymentMapper {
    @Mapping(target="cashierId",source="cashier.id")
    @Mapping(target="cashRegisterSessionId",source="cashRegisterSession.id")
    SalePaymentResponseDTO toResponseDTO(SalePayment payment);
}
