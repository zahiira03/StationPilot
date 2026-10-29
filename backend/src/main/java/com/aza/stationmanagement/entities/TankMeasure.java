package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.TankMeasureStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "tank_measures")
@Getter
@Setter
@NoArgsConstructor
public class TankMeasure {

    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    private Long id;

    @Column(name = "temperature")
    private Double temperature;

    @Column(name = "water_Level")
    private Double waterLevel;

    @Column(name = "measured_Stock")
    private double measuredStock;

    @Column(name = "theoretical_stock", nullable = false)
    private double theoreticalStock;

    @Column(name = "stock_difference", nullable = false)
    private double difference;

    @Column(name ="measured_At")
    private LocalDateTime measuredAt;

    @Column(name = "remark", length = 500)
    private String remark;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "performed_by_id", nullable = false)
    private AppUser performedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "measure_status", nullable = false)
    private TankMeasureStatus measureStatus = TankMeasureStatus.VALID;

    @Column(name = "invalidated_at")
    private LocalDateTime invalidatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invalidated_by_id")
    private AppUser invalidatedBy;

    @Column(name = "invalidation_reason", length = 500)
    private String invalidationReason;


    // relation de possessed entre tank et tankmeasure : Tank 1-----1..* TankMeasure
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tank_id", nullable = false)
    private Tank tank;

}
