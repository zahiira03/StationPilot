package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.alert.AlertResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AlertService {
    Page<AlertResponseDTO> findAllByStation(Long stationId, Pageable pageable);
    Page<AlertResponseDTO> findAllByTank(Long tankId, Pageable pageable);
    AlertResponseDTO acknowledge(Long alertId);
    AlertResponseDTO addInvestigation(Long alertId, String note);
    AlertResponseDTO resolve(Long alertId, String comment);
}
