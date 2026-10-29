package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "sale_payments")
@Getter
@Setter
@NoArgsConstructor
public class SalePayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(name="cash_received",precision=19,scale=2) private BigDecimal cashReceived;
    @Column(name="change_given",nullable=false,precision=19,scale=2) private BigDecimal changeGiven=BigDecimal.ZERO;
    @Column(name="operation_key",nullable=false,length=100,unique=true) private String operationKey;
    @Column(name="failure_reason",length=500) private String failureReason;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cashier_id",nullable=false) private AppUser cashier;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cash_register_session_id",nullable=false) private CashRegisterSession cashRegisterSession;

    @Column(name = "external_reference", length = 100)
    private String externalReference;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
