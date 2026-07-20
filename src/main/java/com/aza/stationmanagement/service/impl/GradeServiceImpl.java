package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.grade.GradeRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.mapper.GradeMapper;
import com.aza.stationmanagement.repository.GradeRepository;
import com.aza.stationmanagement.service.interfaces.GradeService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeServiceImpl implements GradeService {

    private final GradeRepository gradeRepository;
    private final GradeMapper gradeMapper;

    @Override
    @Transactional
    public GradeResponseDTO create(GradeRequestDTO requestDTO) {

        String normalizedCode = requestDTO.getCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (gradeRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new IllegalArgumentException(
                    "Grade already exists with code: " + normalizedCode
            );
        }

        Grade grade = gradeMapper.toEntity(requestDTO);

        grade.setCode(normalizedCode);
        grade.setName(requestDTO.getName().trim());

        Grade savedGrade = gradeRepository.save(grade);

        return gradeMapper.toResponseDTO(savedGrade);
    }

    @Override
    public GradeResponseDTO findById(Long id) {

        Grade grade = gradeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Grade not found with id: " + id
                ));

        return gradeMapper.toResponseDTO(grade);
    }

    @Override
    public     List<GradeResponseDTO> findAllByStationId(Long stationId) {

        return gradeRepository.findAllByTank_Station_Id(stationId)
                .stream()
                .map(gradeMapper::toResponseDTO)
                .toList();
    }
}