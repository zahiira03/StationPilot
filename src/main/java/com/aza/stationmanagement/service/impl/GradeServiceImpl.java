package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.grade.GradeCreateDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.dto.grade.GradeUpdateDTO;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.GradeMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.service.interfaces.GradeService;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeServiceImpl implements GradeService {

    private final GradeRepository gradeRepository;
    private final TankRepository tankRepository;
    private final StationRepository stationRepository;
    private final NozzleRepository nozzleRepository;
    private final TransactionRepository transactionRepository;
    private final GradeMapper gradeMapper;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public GradeResponseDTO create(GradeCreateDTO requestDTO) {
        Tank tank = tankRepository.findById(requestDTO.getTankId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tank not found with id: " + requestDTO.getTankId())
                );


          //A tank can contain only one grade.
        if (tank.getGrade() != null) {
            throw new BusinessRuleException("Tank already has an assigned grade");
        }

        Long stationId = tank.getStation().getId();
        currentUserService.requireSameStation(stationId);

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());


         // The grade code must be unique inside the station.
        if (gradeRepository.existsByCodeAndTank_Station_Id(
                normalizedCode,
                stationId
        )) {
            throw new ResourceAlreadyExistsException(
                    "A grade with code " + normalizedCode + " already exists in this station");
        }

        Grade grade = gradeMapper.toEntity(requestDTO);
        grade.setCode(normalizedCode);
        grade.setName(requestDTO.getName().trim());
        grade.setTank(tank);
        tank.setGrade(grade);
        Grade savedGrade = gradeRepository.save(grade);
        tankRepository.save(tank);

        return gradeMapper.toResponseDTO(savedGrade);
    }

    @Override
    public GradeResponseDTO findById(Long gradeId) {

        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Grade not found with id: " + gradeId)
                );
        currentUserService.requireSameStation(grade.getTank().getStation().getId());

        return gradeMapper.toResponseDTO(grade);
    }

    @Override
    public List<GradeResponseDTO> findAllByStation(Long stationId) {

        currentUserService.requireSameStation(stationId);

        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Station not found with id: " + stationId);
        }

        return gradeRepository
                .findAllByTank_Station_IdOrderByCodeAsc(stationId)
                .stream()
                .map(gradeMapper::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public GradeResponseDTO update(Long gradeId, GradeUpdateDTO requestDTO) {

        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Grade not found with id: " + gradeId)
                );
        currentUserService.requireSameStation(grade.getTank().getStation().getId());

        if (nozzleRepository.existsByGradeIdAndNozzleStatus(gradeId, NozzleStatus.FUELLING)) {
            throw new BusinessRuleException("Grade cannot be updated while fuelling is in progress");
        }

        Tank currentTank = grade.getTank();

        Tank targetTank = tankRepository.findById(requestDTO.getTankId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tank not found with id: " + requestDTO.getTankId())
                );
        currentUserService.requireSameStation(targetTank.getStation().getId());

        boolean tankChanged = !currentTank.getId().equals(targetTank.getId());

        if (tankChanged) {

            Long currentStationId = currentTank.getStation().getId();

            Long targetStationId = targetTank.getStation().getId();

            if (!currentStationId.equals(targetStationId)) {
                throw new BusinessRuleException(
                        "Grade can only be moved to another tank within the same station"
                );
            }

            if (targetTank.getGrade() != null && !targetTank.getGrade().getId().equals(gradeId)) {

                throw new BusinessRuleException("Target tank already has an assigned grade");
            }

            if (Double.compare(currentTank.getCurrentStock(), 0.0) != 0) {
                throw new BusinessRuleException(
                        "Grade cannot be moved because its current tank still contains fuel"
                );
            }

            if (Double.compare(targetTank.getCurrentStock(), 0.0) != 0 ) {
                throw new BusinessRuleException(
                        "Grade cannot be assigned because the target tank is not empty"
                );
            }
        }

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        Long targetStationId = targetTank.getStation().getId();

        if (gradeRepository.existsByCodeAndTank_Station_IdAndIdNot(
                normalizedCode,
                targetStationId,
                gradeId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another grade with code " + normalizedCode + " already exists in this station"
            );
        }

        gradeMapper.updateEntity(requestDTO, grade);

        grade.setCode(normalizedCode);
        grade.setName(requestDTO.getName().trim());

        if (tankChanged) {
            currentTank.setGrade(null);
            targetTank.setGrade(grade);
            grade.setTank(targetTank);
        }

        Grade updatedGrade = gradeRepository.save(grade);
        return gradeMapper.toResponseDTO(updatedGrade);
    }



    @Override
    @Transactional
    public GradeResponseDTO updatePrice(
            Long gradeId,
            Double pricePerLiter
    ) {
        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Grade not found with id: " + gradeId)
                );
        currentUserService.requireSameStation(grade.getTank().getStation().getId());


        if (Double.compare(grade.getPricePerLiter(), pricePerLiter) == 0) {
            throw new BusinessRuleException(
                    "Grade already has this price"
            );
        }

        if (nozzleRepository.existsByGradeIdAndNozzleStatus(gradeId, NozzleStatus.FUELLING))
        {
            throw new BusinessRuleException("Grade price cannot be updated while fuelling is in progress");
        }

        grade.setPricePerLiter(pricePerLiter);

        Grade updatedGrade = gradeRepository.save(grade);

        return gradeMapper.toResponseDTO(updatedGrade);
    }

    @Override
    @Transactional
    public void delete(Long gradeId) {

        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Grade not found with id: " + gradeId
                        )
                );
        currentUserService.requireSameStation(grade.getTank().getStation().getId());

        if (nozzleRepository.existsByGradeId(gradeId)) {
            throw new BusinessRuleException(
                    "Grade cannot be deleted because it is assigned to one or more nozzles"
            );
        }

        Tank tank = grade.getTank();

        if (tank != null
                && Double.compare(tank.getCurrentStock(), 0.0) != 0) {

            throw new BusinessRuleException(
                    "Grade cannot be deleted because its tank is not empty"
            );
        }

        if (tank != null) {
            tank.setGrade(null);
            grade.setTank(null);

            tankRepository.save(tank);
        }

        gradeRepository.delete(grade);
    }

    }
