package com.aza.stationmanagement.dto.fueltransaction;
import jakarta.validation.constraints.*;
import lombok.*;
@Getter @Setter public class UnpaidReportDTO { @NotBlank @Size(max=500) private String reason; }
