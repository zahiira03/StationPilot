package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.grade.*;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import com.aza.stationmanagement.exception.*;
import com.aza.stationmanagement.mapper.GradeMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.GradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class GradeServiceImpl implements GradeService {
    private final GradeRepository gradeRepository;
    private final StationRepository stationRepository;
    private final NozzleRepository nozzleRepository;
    private final GradeMapper gradeMapper;
    private final CurrentUserService currentUserService;

    @Override @Transactional
    public GradeResponseDTO create(GradeCreateDTO dto) {
        Station station = stationRepository.findById(dto.getStationId()).orElseThrow(() -> new ResourceNotFoundException("Station not found with id: " + dto.getStationId()));
        currentUserService.requireSameStation(station.getId());
        String code=normalizeIdentifier(dto.getCode());
        if (gradeRepository.existsByCodeAndStationId(code,station.getId())) throw new ResourceAlreadyExistsException("A grade with code " + code + " already exists in this station");
        Grade grade=gradeMapper.toEntity(dto); grade.setStation(station); grade.setCode(code); grade.setName(dto.getName().trim());
        return gradeMapper.toResponseDTO(gradeRepository.save(grade));
    }
    @Override public GradeResponseDTO findById(Long id) { Grade g=require(id); return gradeMapper.toResponseDTO(g); }
    @Override public List<GradeResponseDTO> findAllByStation(Long stationId) {
        currentUserService.requireSameStation(stationId);
        if(!stationRepository.existsById(stationId)) throw new ResourceNotFoundException("Station not found with id: "+stationId);
        return gradeRepository.findAllByStationIdOrderByCodeAsc(stationId).stream().map(gradeMapper::toResponseDTO).toList();
    }
    @Override @Transactional
    public GradeResponseDTO update(Long id, GradeUpdateDTO dto) {
        Grade grade=require(id);
        if(!grade.getStation().getId().equals(dto.getStationId())) throw new BusinessRuleException("A grade cannot be moved to another station");
        if(nozzleRepository.existsByTankGradeIdAndNozzleStatus(id, NozzleStatus.FUELLING)) throw new BusinessRuleException("Grade cannot be updated while fuelling is in progress");
        String code=normalizeIdentifier(dto.getCode());
        if(gradeRepository.existsByCodeAndStationIdAndIdNot(code,dto.getStationId(),id)) throw new ResourceAlreadyExistsException("Another grade with this code exists in the station");
        gradeMapper.updateEntity(dto,grade); grade.setCode(code); grade.setName(dto.getName().trim());
        return gradeMapper.toResponseDTO(gradeRepository.save(grade));
    }
    @Override @Transactional
    public GradeResponseDTO updatePrice(Long id, Double price) {
        Grade grade=require(id);
        if(nozzleRepository.existsByTankGradeIdAndNozzleStatus(id,NozzleStatus.FUELLING)) throw new BusinessRuleException("Grade price cannot be updated while fuelling is in progress");
        if(Double.compare(grade.getPricePerLiter(),price)==0) throw new BusinessRuleException("Grade already has this price");
        grade.setPricePerLiter(price); return gradeMapper.toResponseDTO(gradeRepository.save(grade));
    }
    @Override @Transactional
    public void delete(Long id) {
        Grade grade=require(id);
        if(!grade.getTanks().isEmpty()) throw new BusinessRuleException("Grade cannot be deleted while assigned to tanks");
        gradeRepository.delete(grade);
    }
    private Grade require(Long id) { Grade g=gradeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Grade not found with id: "+id)); currentUserService.requireSameStation(g.getStation().getId()); return g; }
}
