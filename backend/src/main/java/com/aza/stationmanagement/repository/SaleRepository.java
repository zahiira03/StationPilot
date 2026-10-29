package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Sale;
import com.aza.stationmanagement.entities.enums.SaleStatus;
import com.aza.stationmanagement.entities.enums.SaleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {

    boolean existsByCashierId(Long cashierId);

    boolean existsByReference(String reference);

    Optional<Sale> findByIdAndStationId(Long saleId, Long stationId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) Optional<Sale> findWithLockById(Long id);

    Page<Sale> findAllByStationIdOrderByCreatedAtDesc(Long stationId, Pageable pageable);

    Page<Sale> findAllByCashRegisterSessionIdOrderByCreatedAtDesc(Long sessionId, Pageable pageable);

    Page<Sale> findAllByCashRegisterSessionIdAndStatusOrderByPaidAtDescIdDesc(
            Long sessionId, SaleStatus status, Pageable pageable);

    Page<Sale> findAllByCashRegisterSessionIdAndStatusAndSaleTypeOrderByPaidAtDescIdDesc(
            Long sessionId, SaleStatus status, SaleType saleType, Pageable pageable);

    @Query("""
            select coalesce(sum(sale.changeAmount), 0)
            from Sale sale
            where sale.cashRegisterSession.id = :sessionId
              and sale.status = com.aza.stationmanagement.entities.enums.SaleStatus.PAID
            """)
    java.math.BigDecimal sumChangeAmountForPaidSales(@Param("sessionId") Long sessionId);
}
