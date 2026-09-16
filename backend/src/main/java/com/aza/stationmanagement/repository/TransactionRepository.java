package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    boolean existsByOperatorId(Long operatorId);
    Optional<Transaction> findByOperationKey(String operationKey);
    boolean existsByNozzleIdAndTransactionStatusIn(Long nozzleId,Collection<TransactionStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE) Optional<Transaction> findWithLockById(Long id);
    Page<Transaction> findAllByNozzlePumpStationIdOrderByCreatedAtDesc(Long stationId,Pageable pageable);

    @Query("""
            select coalesce(sum(tx.authorizedVolume), 0)
            from Transaction tx
            where tx.nozzle.tank.id = :tankId
              and tx.transactionStatus in :statuses
            """)
    Double sumAuthorizedVolumeByTankAndStatuses(
            @Param("tankId") Long tankId,
            @Param("statuses") Collection<TransactionStatus> statuses);

    @Query("""
            select coalesce(sum(tx.authorizedVolume), 0)
            from Transaction tx
            where tx.nozzle.tank.id = :tankId
              and tx.id <> :excludedTransactionId
              and tx.transactionStatus in :statuses
            """)
    Double sumAuthorizedVolumeByTankAndStatusesExcluding(
            @Param("tankId") Long tankId,
            @Param("excludedTransactionId") Long excludedTransactionId,
            @Param("statuses") Collection<TransactionStatus> statuses);
}
