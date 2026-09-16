package com.aza.stationmanagement.dto.delivery;
import com.aza.stationmanagement.entities.enums.DeliveryStatus;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;
@Getter @Setter
public class DeliveryReceiptResponseDTO {
 private Long id; private String code; private Long stationId; private String stationName;
 private Long supplierId; private String supplierCode; private String supplierName;
 private String supplierDeliveryNote; private String truckPlateNumber; private String trailerNumber; private String driverName;
 private LocalDateTime arrivalAt, unloadingStartedAt, unloadingEndedAt, createdAt, submittedAt, validatedAt, rejectedAt;
 private double tolerancePercentage; private String remarks, issueReport, decisionReason;
 private DeliveryStatus deliveryStatus; private Long createdById, validatedById, rejectedById;
 private List<ReceptionDetailResponseDTO> receptionDetails;
}
