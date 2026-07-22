package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.grade.GradePriceRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeRequestDTO;
import com.aza.stationmanagement.dto.grade.GradeResponseDTO;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.GradeMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.service.interfaces.GradeService;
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

    @Override
    @Transactional
    public GradeResponseDTO create(
            Long tankId,
            GradeRequestDTO requestDTO
    ) {
        Tank tank = tankRepository.findById(tankId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Tank not found with id: " + tankId
                        )
                );


          //A tank can contain only one grade.
        if (tank.getGrade() != null) {
            throw new BusinessRuleException(
                    "Tank already has an assigned grade"
            );
        }

        Long stationId = tank.getStation().getId();

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());


         // The grade code must be unique inside the station.
        if (gradeRepository.existsByCodeAndTank_Station_Id(
                normalizedCode,
                stationId
        )) {
            throw new ResourceAlreadyExistsException(
                    "A grade with code "
                            + normalizedCode
                            + " already exists in this station"
            );
        }

        Grade grade = gradeMapper.toEntity(requestDTO);
        grade.setCode(normalizedCode);
        grade.setName(requestDTO.getName().trim());
        Grade savedGrade = gradeRepository.save(grade);
        tank.setGrade(savedGrade);
        savedGrade.setTank(tank);
        tankRepository.save(tank);

        return gradeMapper.toResponseDTO(savedGrade);
    }

    @Override
    public GradeResponseDTO findById(Long gradeId) {

        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Grade not found with id: " + gradeId
                        )
                );

        return gradeMapper.toResponseDTO(grade);
    }

    @Override
    public List<GradeResponseDTO> findAllByStation(Long stationId) {

        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException(
                    "Station not found with id: " + stationId
            );
        }

        return gradeRepository
                .findAllByTank_Station_IdOrderByCodeAsc(stationId)
                .stream()
                .map(gradeMapper::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public GradeResponseDTO update(Long gradeId, GradeRequestDTO requestDTO) {

        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Grade not found with id: " + gradeId
                        )
                );

        /*
         * The grade cannot be modified while one of its
         * nozzles is currently dispensing fuel.
         */
        if (nozzleRepository.existsByGradeIdAndNozzleStatus(
                gradeId,
                NozzleStatus.FUELLING
        )) {
            throw new BusinessRuleException(
                    "Grade cannot be updated while fuelling is in progress"
            );
        }

        Long stationId = grade.getTank()
                .getStation()
                .getId();

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        //code unique in stationn
        if (gradeRepository.existsByCodeAndTank_Station_IdAndIdNot(
                normalizedCode,
                stationId,
                gradeId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another grade with code "
                            + normalizedCode
                            + " already exists in this station"
            );
        }

        gradeMapper.updateEntity(requestDTO, grade);

        grade.setCode(normalizedCode);
        grade.setName(requestDTO.getName().trim());

        Grade updatedGrade = gradeRepository.save(grade);

        return gradeMapper.toResponseDTO(updatedGrade);
    }



    @Override
    @Transactional
    public GradeResponseDTO updatePrice(
            Long gradeId,
            GradePriceRequestDTO requestDTO
    ) {
        Grade grade = gradeRepository.findById(gradeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Grade not found with id: " + gradeId
                        )
                );

        double newPrice = requestDTO.getPricePerLiter();

        if (Double.compare(
                grade.getPricePerLiter(),
                newPrice
        ) == 0) {
            throw new BusinessRuleException(
                    "Grade already has this price"
            );
        }

        if (nozzleRepository.existsByGradeIdAndNozzleStatus(
                gradeId,
                NozzleStatus.FUELLING
        )) {
            throw new BusinessRuleException(
                    "Grade price cannot be updated while fuelling is in progress"
            );
        }

        grade.setPricePerLiter(newPrice);

        Grade updatedGrade = gradeRepository.save(grade);

        return gradeMapper.toResponseDTO(updatedGrade);
    }

    // me reste delete

    }
