package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.grade.GradeCreateDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.dto.grade.GradeUpdateDTO;

import java.util.List;

public interface GradeService {

    GradeResponseDTO create(GradeCreateDTO requestDTO);
    GradeResponseDTO findById(Long id);
    List<GradeResponseDTO> findAllByStation(Long stationId);
    GradeResponseDTO update(Long gradeId, GradeUpdateDTO requestDTO);
    GradeResponseDTO updatePrice(Long gradeId, Double pricePerLiter );
    //void delete(Long gradeId);
}