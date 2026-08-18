package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.AlertSeverity;
import com.aza.stationmanagement.entities.enums.AlertStatus;
import com.aza.stationmanagement.entities.enums.AlertType;
import com.aza.stationmanagement.entities.enums.Unit;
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
@Table(name = "alerts")
@Getter
@Setter
@NoArgsConstructor
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code")
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type")
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_severity")
    private AlertSeverity alertSeverity;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_status")
    private AlertStatus alertStatus;

    @Column(name = "title")
    private String title;

    @Column(name = "message")
    private String message;

    @Column(name = "observed_value")
    private double observedValue;

    @Column(name = "expected_value")
    private double expectedValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit")
    private Unit unit;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    // relation "declenche"
    @ManyToOne
    @JoinColumn(name = "tank_id", nullable = false)
    private Tank tank;
}
