package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.TankStatus;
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

    @Column(name= "currentStock")
    private double currentStock;

    @Column(name = "minimum_Alert_Level")
    private double minimumAlertLevel;

    @Column(name = "critical_Level")
    private double criticalLevel;

    @Column(name = "allowed_Difference_Threshold")
    private double allowedDifferenceThreshold;

    @Column(name = "location")
    private String location;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private TankStatus status = TankStatus.NORMAL;

    @OneToMany(mappedBy = "tank" ,cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TankMeasure> tankMeasures ;

    @OneToMany(mappedBy = "tank",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReceptionDetail> receptionDetails;


    @OneToMany(mappedBy = "tank" ,cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Alert> alerts;

    // relation "contains" — Station 1 *-- 1..* Tank
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    // relation "contains" — Tank 1 --> 1 Grade
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "grade_id",
            nullable = false,
            unique = true
    )
    private Grade grade;
}
