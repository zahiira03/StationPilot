package com.aza.stationmanagement.dto.grade;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GradeResponseDTO {

    private Long id;

    private String code;

    private String name;

    private double pricePerLiter;

    private Long stationId;

    private List<Long> tankIds;

    private List<String> tankCodes;
}
