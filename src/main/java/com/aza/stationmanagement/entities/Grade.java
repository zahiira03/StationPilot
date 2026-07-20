package com.aza.stationmanagement.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grades")
@Getter
@Setter
@NoArgsConstructor
public class Grade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "code",
            nullable = false,
            unique = true,
            length = 50
    )
    private String code;

    @Column(
            name = "name",
            nullable = false,
            length = 100
    )
    private String name;

    @Column(
            name = "price_per_liter",
            nullable = false
    )
    private double pricePerLiter;

    @OneToOne(
            mappedBy = "grade",
            fetch = FetchType.LAZY
    )
    private Tank tank;

    @OneToMany(
            mappedBy = "grade",
            fetch = FetchType.LAZY
    )
    private List<Nozzle> nozzles = new ArrayList<>();


    @OneToMany(mappedBy = "grade",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryReceipt> deliveryReceipts;
}
