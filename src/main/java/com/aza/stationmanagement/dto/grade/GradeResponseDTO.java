package com.aza.stationmanagement.dto.grade;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GradeResponseDTO {

    private Long id;

    private String code;

    private String name;

    private double pricePerLiter;

    private Long tankId;

    private String tankCode;
}