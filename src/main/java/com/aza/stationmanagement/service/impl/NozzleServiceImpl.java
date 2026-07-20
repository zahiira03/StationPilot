package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.nozzle.NozzleRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.NozzleMapper;
import com.aza.stationmanagement.repository.GradeRepository;
import com.aza.stationmanagement.repository.NozzleRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.service.interfaces.NozzleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NozzleServiceImpl implements NozzleService {

    private final NozzleRepository nozzleRepository;
    private final PumpRepository pumpRepository;
    private final GradeRepository gradeRepository;
    private final NozzleMapper nozzleMapper;

    @Override
    @Transactional
    public NozzleResponseDTO create(Long pumpId, NozzleRequestDTO requestDTO) {

        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pump not found with id: " + pumpId
                ));

        Grade grade = gradeRepository.findById(requestDTO.getGradeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Grade not found with id: " + requestDTO.getGradeId()
                ));

        Nozzle nozzle = nozzleMapper.toEntity(requestDTO);

        nozzle.setPump(pump);
        nozzle.setGrade(grade);

        Nozzle savedNozzle = nozzleRepository.save(nozzle);

        return nozzleMapper.toResponseDTO(savedNozzle);
    }

    @Override
    public NozzleResponseDTO findById(Long id) {

        Nozzle nozzle = nozzleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Nozzle not found with id: " + id
                ));

        return nozzleMapper.toResponseDTO(nozzle);
    }

    @Override
    public List<NozzleResponseDTO> findAllByPumpId(Long pumpId) {

        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pump not found with id: " + pumpId
                ));

        List<Nozzle> nozzles = nozzleRepository.findByPump(pump);

        return nozzles.stream()
                .map(nozzleMapper::toResponseDTO)
                .toList();
    }
}