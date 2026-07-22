package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.pump.*;
import com.aza.stationmanagement.entities.enums.PumpStatus;

import java.util.List;

public interface PumpService {

    PumpResponseDTO create(Long stationId,PumpRequestDTO requestDTO);
    PumpResponseDTO findById(Long id);
    List<IslandPumpsResponseDTO> findAllByStationGroupedByIsland(Long stationId);
    PumpResponseDTO update(Long pumpId, PumpRequestDTO requestDTO);
    PumpSummaryResponseDTO changeStatus(Long pumpId,  PumpStatusRequestDTO pumpStatusRequestDTO);
    void delete(Long pumpId);
}