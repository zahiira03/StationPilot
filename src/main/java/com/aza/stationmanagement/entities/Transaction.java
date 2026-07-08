package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.PaymentMethod;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.entities.enums.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@NoArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type")
    private TransactionType transactionType;

    @Column(name = "volume")
    private float volume;

    @Column(name = "unit_price")
    private double unitPrice;

    @Column(name = "amount")
    private double amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_status")
    private TransactionStatus transactionStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    @Column(name = "date_time")
    private LocalDateTime dateTime;

    // relation "utilise"
    @ManyToOne
    @JoinColumn(name = "nozzle_id", nullable = false)
    private Nozzle nozzle;

    // constraint: role must be OPERATOR
    // relation "starts"
    @ManyToOne
    @JoinColumn(name = "operator_id", nullable = false)
    private AppUser operator;

    // constraint: role must be CASHIER
    // nullable car rempli seulement après encaissement
    // relation "collects"
    @ManyToOne
    @JoinColumn(name = "cashier_id", nullable = true)
    private AppUser cashier;
}
