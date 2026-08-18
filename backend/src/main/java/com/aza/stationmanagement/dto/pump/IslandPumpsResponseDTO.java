package com.aza.stationmanagement.dto.pump;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IslandPumpsResponseDTO {

    private String islandCode;
    private List<PumpSummaryResponseDTO> pumps;
}