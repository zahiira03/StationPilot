package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.pump.*;
import com.aza.stationmanagement.entities.enums.PumpStatus;

import java.util.List;

public interface PumpService {

    PumpResponseDTO create(PumpCreateDTO requestDTO);
    PumpResponseDTO findById(Long pumpId);
    List<IslandPumpsResponseDTO> findAllByStationGroupedByIsland(Long stationId);
    PumpResponseDTO update(Long pumpId, PumpUpdateDTO requestDTO);
    PumpResponseDTO changeStatus(Long pumpId,  PumpStatus status );
    void delete(Long pumpId);
}