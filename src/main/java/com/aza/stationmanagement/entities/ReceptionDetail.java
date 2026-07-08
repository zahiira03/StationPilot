package com.aza.stationmanagement.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// classe d'association entre DeliveryReceipt et Tank (relation many-to-many portant ces attributs)
@Entity
@Table(name = "reception_details")
@Getter
@Setter
@NoArgsConstructor
public class ReceptionDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quantity_received")
    private double quantityReceived;

    @Column(name = "level_before")
    private double levelBefore;

    @Column(name = "level_after")
    private double levelAfter;

    @Column(name = "remarks")
    private String remarks;

    @ManyToOne
    @JoinColumn(name = "delivery_receipt_id", nullable = false)
    private DeliveryReceipt deliveryReceipt;

    @ManyToOne
    @JoinColumn(name = "tank_id", nullable = false)
    private Tank tank;
}
