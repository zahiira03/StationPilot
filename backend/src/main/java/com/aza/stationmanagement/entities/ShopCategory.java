package com.aza.stationmanagement.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "shop_categories", uniqueConstraints = {
        @UniqueConstraint(name = "uk_shop_categories_station_code", columnNames = {"station_id", "code"}),
        @UniqueConstraint(name = "uk_shop_categories_station_name", columnNames = {"station_id", "normalized_name"})
})
@Getter @Setter @NoArgsConstructor
public class ShopCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 64)
    private String code;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(name = "normalized_name", nullable = false, length = 100)
    private String normalizedName;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;
}
