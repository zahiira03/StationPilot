package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.CashRegisterSessionStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cash_register_sessions")
@Getter
@Setter
@NoArgsConstructor
public class CashRegisterSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference", nullable = false, length = 50, unique = true)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cashier_id", nullable = false)
    private AppUser cashier;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CashRegisterSessionStatus status;

    @Column(name = "opening_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(name = "expected_closing_balance", precision = 19, scale = 2)
    private BigDecimal expectedClosingBalance;

    @Column(name = "actual_closing_balance", precision = 19, scale = 2)
    private BigDecimal actualClosingBalance;

    @Column(name = "difference", precision = 19, scale = 2)
    private BigDecimal difference;

    @Column(name = "opened_at", nullable = false)
    private LocalDateTime openedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @OneToMany(mappedBy = "cashRegisterSession")
    private List<Sale> sales = new ArrayList<>();
}
