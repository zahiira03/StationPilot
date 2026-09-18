package com.aza.stationmanagement.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.aza.stationmanagement.entities.enums.ShopItemCategory;

@Entity
@Table(
        name = "shop_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_shop_items_station_code",
                columnNames = {"station_id", "code"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class ShopItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private ShopItemCategory category = ShopItemCategory.OTHER;

    @Column(name = "selling_price", nullable = false, precision = 19, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "stock", nullable = false)
    private int stock;

    @Column(name = "minimum_stock", nullable = false)
    private int minimumStock;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "image_public_id", length = 255)
    private String imagePublicId;

    @Column(name = "image_version")
    private Long imageVersion;

    @Column(name = "image_secure_url", length = 1000)
    private String imageSecureUrl;

    @Column(name = "image_alt_text", length = 255)
    private String imageAltText;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;
}
