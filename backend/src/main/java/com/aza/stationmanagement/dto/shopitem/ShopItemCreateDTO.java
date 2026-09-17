package com.aza.stationmanagement.dto.shopitem;

import com.aza.stationmanagement.entities.enums.ShopItemCategory;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ShopItemCreateDTO {

    @NotBlank
    @Size(max = 50)
    private String code;

    @NotBlank
    @Size(max = 150)
    private String name;

    @NotNull
    private ShopItemCategory category;

    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal sellingPrice;

    @Min(0)
    private int initialStock;

    @Min(0)
    private int minimumStock;

    @NotNull
    private Long stationId;
}
