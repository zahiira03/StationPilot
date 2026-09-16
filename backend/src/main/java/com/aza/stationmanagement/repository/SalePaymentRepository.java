package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.SalePayment;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import com.aza.stationmanagement.entities.enums.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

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
}
