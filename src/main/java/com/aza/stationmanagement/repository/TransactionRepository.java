package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Transaction;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository
        extends JpaRepository<Transaction, Long> {

    boolean existsByNozzleIdAndTransactionStatus(Long nozzleId, TransactionStatus transactionStatus);

    List<Transaction> findAllByNozzlePumpStationIdOrderByStartDateDesc(Long stationId);
    List<Transaction> findAllByNozzlePumpIdOrderByStartDateDesc(Long pumpId);
    List<Transaction> findAllByNozzleIdOrderByStartDateDesc(Long nozzleId);
}