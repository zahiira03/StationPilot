package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Transaction;
import com.aza.stationmanagement.repository.projection.FuelDistributionProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.entities.enums.SaleStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.*;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    boolean existsByOperatorId(Long operatorId);

    Optional<Transaction> findByOperationKey(String operationKey);

    boolean existsByNozzleIdAndTransactionStatusIn(Long nozzleId, Collection<TransactionStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Transaction> findWithLockById(Long id);

    Page<Transaction> findAllByNozzlePumpStationIdOrderByCreatedAtDesc(Long stationId, Pageable pageable);

    long countByNozzlePumpStationIdInAndTransactionStatus(
            Collection<Long> stationIds, TransactionStatus transactionStatus);

    Page<Transaction> findAllByNozzlePumpStationIdAndTransactionStatusAndSaleStatusInOrderByDispensedAtAscIdAsc(
            Long stationId, TransactionStatus transactionStatus, Collection<SaleStatus> saleStatuses, Pageable pageable);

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

    @Query("""
            select coalesce(sum(tx.amount), 0)
            from Transaction tx
            where tx.nozzle.pump.station.id in :stationIds
              and tx.transactionStatus = :status
            """)
    Double sumAmountByStationIdsAndStatus(
            @Param("stationIds") Collection<Long> stationIds,
            @Param("status") TransactionStatus status);

    @Query("""
            select coalesce(sum(tx.actualVolume), 0)
            from Transaction tx
            where tx.nozzle.pump.station.id in :stationIds
              and tx.transactionStatus = :status
            """)
    Double sumActualVolumeByStationIdsAndStatus(
            @Param("stationIds") Collection<Long> stationIds,
            @Param("status") TransactionStatus status);

    @Query("""
            select coalesce(sum(tx.actualVolume), 0.0) as totalVolume,
                   count(tx.id) as transactionCount
            from Transaction tx
            where tx.nozzle.pump.station.id = :stationId
              and tx.transactionStatus = :status
              and tx.dispensedAt >= :from
              and tx.dispensedAt < :to
            """)
    FuelDistributionProjection getFuelDistributionKpis(

            @Param("stationId") Long stationId,

            @Param("status") TransactionStatus status,

            @Param("from") LocalDateTime from,

            @Param("to") LocalDateTime to
    );
}
