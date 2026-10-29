package com.aza.stationmanagement.mapper;
import com.aza.stationmanagement.dto.delivery.DeliveryReceiptResponseDTO;
import com.aza.stationmanagement.entities.DeliveryReceipt;
import org.mapstruct.*;
@Mapper(componentModel="spring",uses=ReceptionDetailMapper.class)
public interface DeliveryReceiptMapper {
 @Mapping(target="stationId",source="station.id") @Mapping(target="stationName",source="station.name")
 @Mapping(target="supplierId",source="supplier.id") @Mapping(target="supplierCode",source="supplier.code")
 @Mapping(target="supplierName",source="supplier.companyName")
 @Mapping(target="createdById",source="createdBy.id") @Mapping(target="validatedById",source="validatedBy.id")
 @Mapping(target="rejectedById",source="rejectedBy.id")
 DeliveryReceiptResponseDTO toResponseDTO(DeliveryReceipt receipt);
}
