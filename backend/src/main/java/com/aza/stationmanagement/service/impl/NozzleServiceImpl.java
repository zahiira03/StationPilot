package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.nozzle.*;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import com.aza.stationmanagement.entities.enums.PumpStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.NozzleMapper;
import com.aza.stationmanagement.repository.GradeRepository;
import com.aza.stationmanagement.repository.NozzleRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.service.interfaces.NozzleService;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NozzleServiceImpl implements NozzleService {

    private final NozzleRepository nozzleRepository;
    private final PumpRepository pumpRepository;
    private final GradeRepository gradeRepository;
    private final NozzleMapper nozzleMapper;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public NozzleResponseDTO create(NozzleCreateDTO requestDTO) {

        Pump pump = pumpRepository.findById(requestDTO.getPumpId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pump not found with id: " + requestDTO.getPumpId())
                );
        currentUserService.requireSameStation(pump.getStation().getId());

        Grade grade = gradeRepository
                .findById(requestDTO.getGradeId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Grade not found with id: " + requestDTO.getGradeId())
                );



        Long pumpStationId = pump.getStation().getId();
        Long gradeStationId = grade.getTank().getStation().getId();

        if (!pumpStationId.equals(gradeStationId)) {
            throw new BusinessRuleException(
                    "Grade does not belong to the pump station"
            );
        }

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        if (nozzleRepository.existsByCodeAndPumpId(normalizedCode, requestDTO.getPumpId())) {
            throw new ResourceAlreadyExistsException(
                    "A nozzle with code "
                            + normalizedCode
                            + " already exists in this pump"
            );
        }

        String normalizedSerialNumber = normalizeIdentifier(requestDTO.getSerialNumber());

        if (normalizedSerialNumber != null && nozzleRepository.existsBySerialNumber(
                normalizedSerialNumber
        )) {
            throw new ResourceAlreadyExistsException(
                    "A nozzle with serial number "
                            + normalizedSerialNumber
                            + " already exists"
            );
        }

        Nozzle nozzle = nozzleMapper.toEntity(requestDTO);

        nozzle.setPump(pump);
        nozzle.setGrade(grade);
        nozzle.setCode(normalizedCode);
        nozzle.setSerialNumber(normalizedSerialNumber);
        nozzle.setNozzleStatus(NozzleStatus.IDLE);
        nozzle.setTotalDispensedVolume(0.0);

        Nozzle savedNozzle = nozzleRepository.save(nozzle);

        return nozzleMapper.toResponseDTO(savedNozzle);
    }

    @Override
    public NozzleResponseDTO findById(Long nozzleId) {

        Nozzle nozzle = nozzleRepository.findById(nozzleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Nozzle not found with id: " + nozzleId
                ));
        currentUserService.requireSameStation(nozzle.getPump().getStation().getId());

        return nozzleMapper.toResponseDTO(nozzle);
    }

    @Override
    public List<NozzleSummaryResponseDTO> findAllByPump(Long pumpId) {
        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() -> new ResourceNotFoundException("Pump not found with id: " + pumpId));
        currentUserService.requireSameStation(pump.getStation().getId());

        return nozzleRepository
                .findAllByPumpIdOrderByCodeAsc(pumpId)
                .stream()
                .map(nozzleMapper::toSummaryResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public NozzleResponseDTO update(
            Long nozzleId,
            NozzleUpdateDTO requestDTO) {

        Nozzle nozzle = nozzleRepository.findById(nozzleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Nozzle not found with id: " + nozzleId
                        )
                );
        currentUserService.requireSameStation(nozzle.getPump().getStation().getId());

        if (nozzle.getNozzleStatus() == NozzleStatus.FUELLING) {
            throw new BusinessRuleException(
                    "Nozzle cannot be updated while fuelling is in progress"
            );
        }

        Pump targetPump = pumpRepository.findById(requestDTO.getPumpId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pump not found with id: "
                                        + requestDTO.getPumpId()
                        )
                );
        currentUserService.requireSameStation(targetPump.getStation().getId());

        Grade targetGrade = gradeRepository.findById(requestDTO.getGradeId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Grade not found with id: "
                                        + requestDTO.getGradeId()
                        )
                );

        if (targetGrade.getTank() == null) {
            throw new BusinessRuleException(
                    "Grade is not assigned to a tank"
            );
        }

        Long targetPumpStationId =
                targetPump.getStation().getId();

        Long targetGradeStationId =
                targetGrade.getTank().getStation().getId();

        if (!targetPumpStationId.equals(targetGradeStationId)) {
            throw new BusinessRuleException(
                    "Grade and pump must belong to the same station"
            );
        }

        boolean pumpChanged =
                !nozzle.getPump().getId().equals(targetPump.getId());

        boolean gradeChanged =
                !nozzle.getGrade().getId().equals(targetGrade.getId());

        if ((pumpChanged || gradeChanged)
                && Double.compare(
                nozzle.getTotalDispensedVolume(),
                0.0
        ) > 0) {

            throw new BusinessRuleException(
                    "Nozzle pump or grade cannot be changed because it has dispensing history"
            );
        }

        /*
         * Recommended physical safety rule:
         * both pumps must be inactive when moving a nozzle.
         */
        if (pumpChanged
                && (nozzle.getPump().getPumpStatus() != PumpStatus.INACTIVE
                || targetPump.getPumpStatus() != PumpStatus.INACTIVE)) {

            throw new BusinessRuleException(
                    "Current and target pumps must be inactive before moving the nozzle"
            );
        }

        String normalizedCode =
                normalizeIdentifier(requestDTO.getCode());

        if (nozzleRepository.existsByCodeAndPumpIdAndIdNot(
                normalizedCode,
                targetPump.getId(),
                nozzleId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another nozzle with code "
                            + normalizedCode
                            + " already exists in the target pump"
            );
        }

        String normalizedSerialNumber =
                normalizeIdentifier(requestDTO.getSerialNumber());

        if (normalizedSerialNumber != null
                && nozzleRepository.existsBySerialNumberAndIdNot(
                normalizedSerialNumber,
                nozzleId
        )) {

            throw new ResourceAlreadyExistsException(
                    "Another nozzle with serial number "
                            + normalizedSerialNumber
                            + " already exists"
            );
        }

        nozzleMapper.updateEntity(requestDTO, nozzle);

        nozzle.setCode(normalizedCode);
        nozzle.setSerialNumber(normalizedSerialNumber);
        nozzle.setPump(targetPump);
        nozzle.setGrade(targetGrade);

        Nozzle updatedNozzle =
                nozzleRepository.save(nozzle);

        return nozzleMapper.toResponseDTO(updatedNozzle);
    }

    @Override
    @Transactional
    public NozzleResponseDTO changeStatus(Long nozzleId, NozzleStatus status) {

        Nozzle nozzle = nozzleRepository.findById(nozzleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Nozzle not found with id: " + nozzleId
                        )
                );
        currentUserService.requireSameStation(nozzle.getPump().getStation().getId());

        NozzleStatus currentStatus = nozzle.getNozzleStatus();

        if (currentStatus == status) {
            throw new BusinessRuleException(
                    "Nozzle already has status: " + status
            );
        }

        if (status == NozzleStatus.FUELLING) {
            throw new BusinessRuleException(
                    "FUELLING status can only be set when a transaction starts"
            );
        }

        if (currentStatus == NozzleStatus.FUELLING) {
            throw new BusinessRuleException(
                    "Nozzle status cannot be changed while fuelling is in progress"
            );
        }

        nozzle.setNozzleStatus(status);

        Nozzle updatedNozzle = nozzleRepository.save(nozzle);

        return nozzleMapper.toResponseDTO(updatedNozzle);
    }

    @Override
    @Transactional
    public void delete(Long nozzleId) {

        Nozzle nozzle = nozzleRepository.findById(nozzleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Nozzle not found with id: " + nozzleId
                        )
                );
        currentUserService.requireSameStation(nozzle.getPump().getStation().getId());

        if (nozzle.getNozzleStatus() == NozzleStatus.FUELLING) {
            throw new BusinessRuleException(
                    "Nozzle cannot be deleted while fuelling is in progress"
            );
        }

        if (nozzle.getTotalDispensedVolume() > 0.0) {
            throw new BusinessRuleException(
                    "Nozzle cannot be deleted because it has dispensing history. "
                            + "Set its status to OUT_OF_SERVICE instead"
            );
        }

        nozzleRepository.delete(nozzle);
    }
}
