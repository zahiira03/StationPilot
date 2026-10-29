package com.aza.stationmanagement.dto.supplier;
import com.aza.stationmanagement.entities.enums.SupplierStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;
@Getter @Setter public class SupplierStatusDTO { @NotNull private SupplierStatus status; }
