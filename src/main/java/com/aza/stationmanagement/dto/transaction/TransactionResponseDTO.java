package com.aza.stationmanagement.dto.transaction;

import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.entities.enums.TransactionType;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class TransactionResponseDTO {

    private Long id;

    private PaymentMethod paymentMethod;

    private double unitPrice;

    private double amount;

    private double volume;

    private TransactionStatus transactionStatus;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private TransactionType transactionType;

    private boolean paid;

    private Long nozzleId;

    private String nozzleCode;

    private Long pumpId;

    private String pumpCode;

    private Long gradeId;

    private String gradeCode;

    private String gradeName;

    private Long tankId;

    private String tankCode;

    private Long stationId;

    private String stationCode;

    private String stationName;

    private Long operatorId;

    private String operatorCode;

    private String operatorFirstName;

    private String operatorLastName;

    private Long cashierId;

    private String cashierCode;

    private String cashierFirstName;

    private String cashierLastName;
}