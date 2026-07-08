package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.NozzleStatus;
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

import java.time.LocalDate;

@Entity
@Table(name = "nozzles")
@Getter
@Setter
@NoArgsConstructor
public class Nozzle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code")
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "nozzle_status")
    private NozzleStatus nozzleStatus;

    @Column(name = "serial_number")
    private String serialNumber;

    @Column(name = "flow_rate")
    private double flowRate;

    @Column(name = "total_dispensed_volume")
    private double totalDispensedVolume;

    @Column(name = "last_maintenance_date")
    private LocalDate lastMaintenanceDate;


    // relation "contains" — Pump 1 *-- 1..* Nozzle
    @ManyToOne
    @JoinColumn(name = "pump_id", nullable = false)
    private Pump pump;

    // relation "distribue" — Nozzle 1..* --> 1 Grade
    @ManyToOne
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;
}
