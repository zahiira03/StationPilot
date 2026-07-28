package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.nozzle.*;
import com.aza.stationmanagement.entities.enums.NozzleStatus;

import java.util.List;

public interface NozzleService {
    NozzleResponseDTO create(NozzleCreateDTO requestDTO);
    NozzleResponseDTO findById(Long id);
    List<NozzleSummaryResponseDTO> findAllByPump(Long pumpId);
    NozzleResponseDTO update(Long nozzleId, NozzleUpdateDTO requestDTO);
    NozzleResponseDTO changeStatus(Long nozzleId, NozzleStatus status );
    void delete(Long nozzleId);
}