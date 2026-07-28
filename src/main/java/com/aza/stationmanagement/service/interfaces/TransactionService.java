package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.transaction.TransactionCompleteDTO;
import com.aza.stationmanagement.dto.transaction.TransactionPaymentDTO;
import com.aza.stationmanagement.dto.transaction.TransactionResponseDTO;
import com.aza.stationmanagement.dto.transaction.TransactionStartDTO;
import com.aza.stationmanagement.dto.transaction.TransactionSummaryResponseDTO;

import java.util.List;

public interface TransactionService {

    TransactionResponseDTO start(TransactionStartDTO requestDTO);

    TransactionResponseDTO findById(Long transactionId);

    List<TransactionSummaryResponseDTO> findAll();

    List<TransactionSummaryResponseDTO> findAllByNozzle(Long nozzleId);

    TransactionResponseDTO complete(
            Long transactionId,
            TransactionCompleteDTO requestDTO
    );

    TransactionResponseDTO pay(
            Long transactionId,
            TransactionPaymentDTO requestDTO
    );

    TransactionResponseDTO cancel(Long transactionId);
}