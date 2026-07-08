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

import java.time.LocalDateTime;

@Entity
@Table(name = "sales")
@Getter
@Setter
@NoArgsConstructor
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quantity")
    private int quantity;

    @Column(name = "unit_price")
    private double unitPrice;

    @Column(name = "amount")
    private double amount;

    @Column(name = "date_time")
    private LocalDateTime dateTime;

    // relation "concerns"
    @ManyToOne
    @JoinColumn(name = "shop_item_id", nullable = false)
    private ShopItem shopItem;

    // constraint: role must be CASHIER
    // relation "sells"
    @ManyToOne
    @JoinColumn(name = "cashier_id", nullable = false)
    private AppUser cashier;
}
