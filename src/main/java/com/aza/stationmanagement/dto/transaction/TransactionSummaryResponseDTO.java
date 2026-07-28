package com.aza.stationmanagement.dto.transaction;

import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.entities.enums.TransactionType;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class TransactionSummaryResponseDTO {

    private Long id;

    private String nozzleCode;

    private String pumpCode;

    private String gradeCode;

    private double unitPrice;

    private double volume;

    private double amount;

    private TransactionStatus transactionStatus;

    private TransactionType transactionType;

    private PaymentMethod paymentMethod;

    private boolean paid;

    private LocalDateTime startDate;

    private LocalDateTime endDate;
}