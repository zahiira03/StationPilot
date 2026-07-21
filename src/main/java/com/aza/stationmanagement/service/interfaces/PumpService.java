package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.pump.IslandPumpsResponseDTO;
import com.aza.stationmanagement.dto.pump.PumpRequestDTO;
import com.aza.stationmanagement.dto.pump.PumpResponseDTO;

import java.util.List;

public interface PumpService {

    PumpResponseDTO create(Long stationId,PumpRequestDTO requestDTO);
    PumpResponseDTO findById(Long id);
    List<IslandPumpsResponseDTO> findAllByStationGroupedByIsland(Long stationId);
    PumpResponseDTO update(Long pumpId, PumpRequestDTO requestDTO);
    //update et delete pas encore faite je dois encore plus comprendre logique metier
}