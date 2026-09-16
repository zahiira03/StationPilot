package com.aza.stationmanagement.mapper;
import com.aza.stationmanagement.dto.supplier.*;
import com.aza.stationmanagement.entities.Supplier;
import org.mapstruct.*;
@Mapper(componentModel="spring")
public interface SupplierMapper {
 @Mapping(target="id",ignore=true) @Mapping(target="supplierStatus",ignore=true) @Mapping(target="deliveryReceipts",ignore=true)
 Supplier toEntity(SupplierRequestDTO dto);
 SupplierResponseDTO toResponseDTO(Supplier supplier);
 @Mapping(target="id",ignore=true) @Mapping(target="supplierStatus",ignore=true) @Mapping(target="deliveryReceipts",ignore=true)
 void update(SupplierRequestDTO dto,@MappingTarget Supplier supplier);
}
