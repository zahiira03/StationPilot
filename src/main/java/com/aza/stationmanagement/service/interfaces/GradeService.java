package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.grade.GradePriceRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;

import java.util.List;

public interface GradeService {

    GradeResponseDTO create(Long tankId, GradeRequestDTO requestDTO);
    GradeResponseDTO findById(Long id);
    List<GradeResponseDTO> findAllByStation(Long stationId);
    GradeResponseDTO update(Long gradeId, GradeRequestDTO requestDTO);
    GradeResponseDTO updatePrice(Long gradeId, GradePriceRequestDTO requestDTO);
    //void delete(Long gradeId);
}