package com.aza.stationmanagement.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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

    @Column(name = "name")
    private String name;

    @Column(name = "price_per_liter")
    private double pricePerLiter;

    @OneToMany(mappedBy = "grade",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tank> tanks;

    @OneToMany(mappedBy = "grade",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryReceipt> deliveryReceipts;
}
