package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.entities.enums.TransactionType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    @Column(name = "unit_price", nullable = false)
    private double unitPrice;

    @Column(nullable = false)
    private double amount;

    @Column(nullable = false)
    private double volume;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_status", nullable = false)
    private TransactionStatus transactionStatus;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    @Column(nullable = false)
    private boolean paid = false;

    @Column(name = "cancellation_reason", length = 255)
    private String cancellationReason;

    // relation "utilise"
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nozzle_id", nullable = false)
    private Nozzle nozzle;

    // relation "starts"
    // règle métier : l'utilisateur doit avoir le rôle OPERATOR
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private AppUser operator;

    // relation "collects"
    // nullable tant que la transaction n'est pas encaissée
    // règle métier : l'utilisateur doit avoir le rôle CASHIER
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cashier_id")
    private AppUser cashier;
}