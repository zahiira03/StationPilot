package com.aza.stationmanagement.dto.fueltransaction;
import jakarta.validation.constraints.*;
import lombok.*;
@Getter @Setter public class DispenseCompleteDTO { @NotNull @Positive private Double actualVolume; @Size(max=500) private String incidentReason; }
