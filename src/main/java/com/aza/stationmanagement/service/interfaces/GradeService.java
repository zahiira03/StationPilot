package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.grade.GradeRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;

import java.util.List;

public interface GradeService {
    GradeResponseDTO create(GradeRequestDTO requestDTO);

    GradeResponseDTO findById(Long id);

    List<GradeResponseDTO> findAllByStationId(Long stationId);
}