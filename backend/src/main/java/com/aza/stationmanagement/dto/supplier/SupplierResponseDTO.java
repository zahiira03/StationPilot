package com.aza.stationmanagement.dto.supplier;
import com.aza.stationmanagement.entities.Address;
import com.aza.stationmanagement.entities.enums.SupplierStatus;
import lombok.*;
@Getter @Setter
public class SupplierResponseDTO {
 private Long id; private String code; private String companyName; private String name;
 private String contactPerson; private String phone; private String email;
 private String taxIdentifier; private String notes; private Address address; private SupplierStatus supplierStatus;
}
