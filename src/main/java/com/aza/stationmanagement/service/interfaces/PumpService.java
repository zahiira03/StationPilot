package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.pump.PumpRequestDTO;
import com.aza.stationmanagement.dto.pump.PumpResponseDTO;

import java.util.List;

public interface PumpService {

    PumpResponseDTO create(PumpRequestDTO requestDTO);
    PumpResponseDTO findById(Long id);
    List<PumpResponseDTO> findAll();
    List<PumpResponseDTO> findAllByStationId(Long stationId);

    //update et delete pas encore faite je dois encore plus comprendre logique metier
}