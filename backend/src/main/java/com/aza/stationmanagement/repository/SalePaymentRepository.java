package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.SalePayment;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.SaleType;
import com.aza.stationmanagement.repository.projection.FuelSalesBreakdownProjection;
import com.aza.stationmanagement.repository.projection.HourlySalesProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDateTime;

@Repository
public interface SalePaymentRepository extends JpaRepository<SalePayment, Long> {
    boolean existsByCashierId(Long cashierId);

    java.util.Optional<SalePayment> findByOperationKey(String operationKey);

    List<SalePayment> findAllBySaleIdOrderByIdAsc(Long saleId);

    @Query("""
            select coalesce(sum(payment.amount), 0)
            from SalePayment payment
            where payment.sale.id = :saleId
              and payment.status = :status
            """)
    BigDecimal sumAmountBySaleIdAndStatus(
            @Param("saleId") Long saleId,
            @Param("status") PaymentStatus status
    );

    @Query("""
            select coalesce(sum(payment.amount), 0)
            from SalePayment payment
            where payment.cashRegisterSession.id = :sessionId
              and payment.paymentMethod = :method
              and payment.status = :status
            """)
    BigDecimal sumAmountBySessionMethodAndStatus(
            @Param("sessionId") Long sessionId,
            @Param("method") PaymentMethod method,
            @Param("status") PaymentStatus status
    );

    @Query("""
            select coalesce(sum(payment.changeGiven), 0)
            from SalePayment payment
            where payment.cashRegisterSession.id = :sessionId
              and payment.status = :status
            """)
    BigDecimal sumChangeGivenBySessionAndStatus(
            @Param("sessionId") Long sessionId,
            @Param("status") PaymentStatus status
    );

    @Query("""
            select coalesce(sum(payment.amount), 0)
            from SalePayment payment
            where payment.sale.station.id = :stationId
              and payment.sale.saleType = :saleType
              and payment.status = :status
              and payment.paidAt >= :from
              and payment.paidAt < :to
            """)
    BigDecimal sumCollectedAmountByStationAndPeriod(
            @Param("stationId") Long stationId,
            @Param("saleType") SaleType saleType,
            @Param("status") PaymentStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
            select hour(payment.paidAt) as hour,
                   sum(case when payment.sale.saleType = :fuelType then payment.amount else 0 end) as fuelAmount,
                   sum(case when payment.sale.saleType = :shopType then payment.amount else 0 end) as shopAmount
            from SalePayment payment
            where payment.sale.station.id = :stationId
              and payment.status = :status
              and payment.paidAt >= :from and payment.paidAt < :to
            group by hour(payment.paidAt)
            order by hour(payment.paidAt)
            """)
    List<HourlySalesProjection> getHourlyCompletedSales(
            @Param("stationId") Long stationId, @Param("status") PaymentStatus status,
            @Param("fuelType") SaleType fuelType, @Param("shopType") SaleType shopType,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select payment.sale.fuelTransaction.nozzle.tank.grade.name as label, sum(payment.amount) as amount
            from SalePayment payment
            where payment.sale.station.id = :stationId
              and payment.sale.saleType = :fuelType and payment.status = :status
              and payment.paidAt >= :from and payment.paidAt < :to
            group by payment.sale.fuelTransaction.nozzle.tank.grade.name
            order by sum(payment.amount) desc
            """)
    List<FuelSalesBreakdownProjection> getFuelSalesBreakdown(
            @Param("stationId") Long stationId, @Param("status") PaymentStatus status,
            @Param("fuelType") SaleType fuelType,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
