package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.NozzleStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;


@Entity
@Table(
        name = "nozzles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_nozzles_pump_code", columnNames = {"pump_id", "code"}),
                @UniqueConstraint(name = "uk_nozzles_serial_number", columnNames = {"serial_number"})
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Nozzle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "nozzle_status", nullable = false, length = 20)
    private NozzleStatus nozzleStatus;

    @Column(name = "serial_number", length = 50)
    private String serialNumber;

    @Column(name = "flow_rate", nullable = false)
    private double flowRate;

    @Column(name = "total_dispensed_volume", nullable = false)
    private double totalDispensedVolume = 0.0;

    @Column(name = "last_maintenance_date")
    private LocalDate lastMaintenanceDate;

    // Aggregation — Pump 1 o-- 1..* Nozzle
    // (pas de cascade : un pistolet et ses transactions survivent au remplacement de la pompe)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pump_id", nullable = false)
    private Pump pump;

    // Association — Nozzle *..1 Grade
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;
}
