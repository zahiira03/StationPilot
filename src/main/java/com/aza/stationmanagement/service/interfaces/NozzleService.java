package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.nozzle.NozzleRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;

import java.util.List;

public interface NozzleService {
    NozzleResponseDTO create(Long pumpId, NozzleRequestDTO requestDTO);


    NozzleResponseDTO findById(Long id);

    List<NozzleResponseDTO> findAllByPumpId(Long pumpId);
}