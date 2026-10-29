package com.aza.stationmanagement.dto.supplier;
import com.aza.stationmanagement.entities.Address;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
@Getter @Setter
public class SupplierRequestDTO {
 @NotBlank @Size(max=50) private String code;
 @NotBlank @Size(max=150) private String companyName;
 @Size(max=150) private String name;
 @Size(max=150) private String contactPerson;
 @Size(max=50) private String phone;
 @Email @Size(max=150) private String email;
 @Size(max=100) private String taxIdentifier;
 @Size(max=500) private String notes;
 @Valid private Address address;
}
