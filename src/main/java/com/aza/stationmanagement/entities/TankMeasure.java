package com.aza.stationmanagement.entities;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "TankMeasures")
@Data

public class TankMeasure {

    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    private Long id;

    @Column(name = "temperature")
    private double temperature;

    @Column(name = "water_Level")
    private double waterLevel;

    @Column(name = "measured_Stock")
    private double measuredStock;

    @Column(name ="measured_At")
    private LocalDateTime measuredAt;


    // relation de possessed entre tank et tankmeasure : Tank 1-----1..* TankMeasure
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tank_id", nullable = false)
    private Tank tank;

}
