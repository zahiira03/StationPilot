package com.aza.stationmanagement.entities;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.Version;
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

    @Column(name = "requested_volume") private Double requestedVolume;
    @Column(name = "requested_amount") private Double requestedAmount;
    @Column(name = "authorized_volume", nullable = false) private double authorizedVolume;
    @Column(name = "actual_volume") private Double actualVolume;

    @Column(name = "unit_price")
    private double unitPrice;

    @Column(name = "amount")
    private Double amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_status")
    private TransactionStatus transactionStatus;

    @Column(name="operation_key",nullable=false,length=100,unique=true) private String operationKey;
    @Column(name="reduced_to_available",nullable=false) private boolean reducedToAvailable;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
    @Column(name="started_at") private LocalDateTime startedAt;
    @Column(name="dispensed_at") private LocalDateTime dispensedAt;
    @Column(name="cancelled_at") private LocalDateTime cancelledAt;
    @Column(name="cancellation_reason",length=500) private String cancellationReason;
    @Version private long version;

    // relation "utilise"
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name = "nozzle_id", nullable = false)
    private Nozzle nozzle;

    // constraint: role must be OPERATOR
    // relation "starts"
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name = "operator_id", nullable = false)
    private AppUser operator;

    @OneToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="sale_id",unique=true)
    private Sale sale;
}
