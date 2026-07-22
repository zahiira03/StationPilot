package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.nozzle.NozzleRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleStatusRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleSummaryResponseDTO;

import java.util.List;

public interface NozzleService {
    NozzleResponseDTO create(Long pumpId, NozzleRequestDTO requestDTO);
    NozzleResponseDTO findById(Long id);
    List<NozzleSummaryResponseDTO> findAllByPump(Long pumpId);
    NozzleResponseDTO update(Long nozzleId, NozzleRequestDTO requestDTO);
    NozzleResponseDTO changeStatus(Long nozzleId, NozzleStatusRequestDTO requestDTO);
    void delete(Long nozzleId);
}