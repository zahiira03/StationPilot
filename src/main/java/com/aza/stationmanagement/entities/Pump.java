package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.PumpStatus;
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
@Table(name = "pumps")
@Getter
@Setter
@NoArgsConstructor
public class Pump {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code")
    private String code;

    @Column(name = "name")
    private String name;

    @Column(name = "serial_number")
    private String serialNumber;

    @Column(name = "total_dispensed_volume")
    private double totalDispensedVolume;

    @Column(name = "island")
    private String island;

    @Enumerated(EnumType.STRING)
    @Column(name = "pump_status")
    private PumpStatus pumpStatus;

    // relation "contains" — Station 1 *-- 1..* Pump
    @ManyToOne
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;
}
