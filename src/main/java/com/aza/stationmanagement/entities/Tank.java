package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.TankStatus;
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

@Entity
@Table(name = "tanks")
@Getter
@Setter
@NoArgsConstructor
public class Tank {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code")
    private String code;

    @Column(name = "name")
    private String name;

    @Column(name = "capacity")
    private double capacity;

    @Column(name = "current_volume")
    private double currentVolume;

    @Column(name = "available_capacity")
    private double availableCapacity;

    @Column(name = "size")
    private double size;

    @Enumerated(EnumType.STRING)
    @Column(name = "tank_status")
    private TankStatus tankStatus;

    @Column(name = "temperature")
    private double temperature;

    @Column(name = "water_level")
    private double waterLevel;

    @Column(name = "minimum_alert_level")
    private double minimumAlertLevel;

    @Column(name = "theoretical_stock")
    private double theoreticalStock;

    @Column(name = "measured_stock")
    private double measuredStock;

    @Column(name = "allowed_difference_threshold")
    private double allowedDifferenceThreshold;

    @Column(name = "location")
    private String location;

    // relation "contains" — Station 1 *-- 1..* Tank
    @ManyToOne
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    // relation "contains" — Tank 1..* --> 1 Grade
    @ManyToOne
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;
}
