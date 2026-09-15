package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.tankmeasure.TankMeasureCreateDTO;
import com.aza.stationmanagement.dto.tankmeasure.TankMeasureResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TankMeasureService {
    TankMeasureResponseDTO create(Long tankId, TankMeasureCreateDTO dto);
    TankMeasureResponseDTO findLatest(Long tankId);
    Page<TankMeasureResponseDTO> findHistory(Long tankId, Pageable pageable);
    TankMeasureResponseDTO invalidate(Long tankId, Long measureId, String reason);
}
