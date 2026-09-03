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


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pump_id", nullable = false)
    private Pump pump;

    // A nozzle draws fuel from one physical tank. Its grade is derived from the tank.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tank_id", nullable = false)
    private Tank tank;
}
