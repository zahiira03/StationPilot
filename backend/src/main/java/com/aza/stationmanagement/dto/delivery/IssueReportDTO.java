package com.aza.stationmanagement.dto.delivery;
import jakarta.validation.constraints.*;
import lombok.*;
@Getter @Setter public class IssueReportDTO { @NotBlank @Size(max=1000) private String issue; }
