package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    boolean existsByOperatorId(Long operatorId);
    boolean existsByCashierId(Long cashierId);
}
