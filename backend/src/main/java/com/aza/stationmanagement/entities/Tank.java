package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.TankOperationalStatus;
import com.aza.stationmanagement.entities.enums.TankStockLevel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tanks")
@Getter
@Setter
@NoArgsConstructor
public class Tank {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id ;

    @Column(name = "code")
    private String code ;

    @Column(name = "name")
    private String name;

    @Column(name = "capacity")
    private double capacity;

    @Column(name= "current_stock", nullable = false)
    private double currentStock;

    @Column(name = "usable_capacity", nullable = false)
    private double usableCapacity;

    @Column(name = "minimum_operational_stock", nullable = false)
    private double minimumOperationalStock;

    @Column(name = "minimum_alert_level")
    private double minimumAlertLevel;

    @Column(name = "critical_level")
    private double criticalLevel;

    @Column(name = "allowed_difference_threshold")
    private double allowedDifferenceThreshold;

    @Column(name = "location")
    private String location;

    @Column(name = "stock_level", nullable = false)
    @Enumerated(EnumType.STRING)
    private TankStockLevel stockLevel = TankStockLevel.EMPTY;

    @Column(name = "operational_status", nullable = false)
    @Enumerated(EnumType.STRING)
    private TankOperationalStatus operationalStatus = TankOperationalStatus.ACTIVE;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "tank" ,cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TankMeasure> tankMeasures = new ArrayList<>();

    @OneToMany(mappedBy = "tank",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReceptionDetail> receptionDetails = new ArrayList<>();


    @OneToMany(mappedBy = "tank" ,cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Alert> alerts = new ArrayList<>();

    // relation "contains" — Station 1 *-- 1..* Tank
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    // Several tanks may store the same grade, but one tank stores only one grade.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;

    @OneToMany(mappedBy = "tank", fetch = FetchType.LAZY)
    private List<Nozzle> nozzles = new ArrayList<>();
}
