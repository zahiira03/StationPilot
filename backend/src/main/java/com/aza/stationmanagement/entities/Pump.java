package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.PumpStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "pumps",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_pumps_station_code",
                        columnNames = {"station_id", "code"}
                ),
                @UniqueConstraint(
                        name = "uk_pumps_serial_number",
                        columnNames = {"serial_number"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Pump {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(nullable = false, length = 20)
    private String code;


    @Column(length = 100)
    private String name;


    @Column(name = "serial_number", length = 50)
    private String serialNumber;


    @Column(name = "total_dispensed_volume", nullable = false)
    private double totalDispensedVolume = 0.0;


    @Column(name = "island_code", nullable = false, length = 50)
    private String islandCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "pump_status", nullable = false, length = 20)
    private PumpStatus pumpStatus = PumpStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;
}