package com.aza.stationmanagement.dto.station;

import com.aza.stationmanagement.entities.Address;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StationResponseDTO {

    private Long id;

    private String code;

    private String name;

    private Address address;

    private int tankCount;

    private int pumpCount;

    private int userCount;

    private Long createdByUserId;
    private double deliveryTolerancePercentage;
}
