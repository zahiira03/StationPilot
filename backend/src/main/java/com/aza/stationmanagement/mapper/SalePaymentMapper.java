package com.aza.stationmanagement.mapper;

import com.aza.stationmanagement.dto.sale.SalePaymentResponseDTO;
import com.aza.stationmanagement.entities.SalePayment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SalePaymentMapper {
    SalePaymentResponseDTO toResponseDTO(SalePayment payment);
}
