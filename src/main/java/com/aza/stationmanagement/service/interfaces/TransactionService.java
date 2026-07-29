package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.transaction.*;

import java.util.List;

public interface TransactionService {

    TransactionResponseDTO start(TransactionStartDTO requestDTO);

    TransactionResponseDTO findById(Long transactionId);
    List<TransactionSummaryResponseDTO> findAllByStation(Long stationId);
    List<TransactionSummaryResponseDTO> findAllByPump(Long pumpId);
    List<TransactionSummaryResponseDTO> findAllByNozzle(Long nozzleId);

    TransactionResponseDTO complete(Long transactionId);
    TransactionResponseDTO pay(Long transactionId, TransactionPaymentDTO requestDTO);
    TransactionResponseDTO cancel(Long transactionId, TransactionCancelDTO requestDTO);
}