package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.nozzle.NozzleRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleResponseDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleStatusRequestDTO;
import com.aza.stationmanagement.dto.nozzle.NozzleSummaryResponseDTO;
import com.aza.stationmanagement.entities.Grade;
import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.NozzleMapper;
import com.aza.stationmanagement.repository.GradeRepository;
import com.aza.stationmanagement.repository.NozzleRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.service.interfaces.NozzleService;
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

    @Override
    @Transactional
    public NozzleResponseDTO create(Long pumpId, NozzleRequestDTO requestDTO) {

        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pump not found with id: " + pumpId
                        )
                );

        Grade grade = gradeRepository
                .findById(requestDTO.getGradeId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Grade not found with id: "
                                        + requestDTO.getGradeId()
                        )
                );



        Long pumpStationId = pump.getStation().getId();
        Long gradeStationId = grade.getTank().getStation().getId();

        if (!pumpStationId.equals(gradeStationId)) {
            throw new BusinessRuleException(
                    "Grade does not belong to the pump station"
            );
        }

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        if (nozzleRepository.existsByCodeAndPumpId(normalizedCode, pumpId)) {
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

        return nozzleMapper.toResponseDTO(nozzle);
    }

    @Override
    public List<NozzleSummaryResponseDTO> findAllByPump(Long pumpId) {
        if (!pumpRepository.existsById(pumpId)) {
            throw new ResourceNotFoundException(
                    "Pump not found with id: " + pumpId
            );
        }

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
            NozzleRequestDTO requestDTO
    ) {
        Nozzle nozzle = nozzleRepository.findById(nozzleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Nozzle not found with id: " + nozzleId
                        )
                );


        if (nozzle.getNozzleStatus() == NozzleStatus.FUELLING) {
            throw new BusinessRuleException(
                    "Nozzle cannot be updated while fuelling is in progress"
            );
        }


        Grade grade = gradeRepository
                .findById(requestDTO.getGradeId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Grade not found with id: "
                                        + requestDTO.getGradeId()
                        )
                );


        Long pumpId = nozzle.getPump().getId();
        Long pumpStationId = nozzle.getPump().getStation().getId();
        Long gradeStationId = grade.getTank().getStation().getId();

        if (!pumpStationId.equals(gradeStationId)) {
            throw new BusinessRuleException(
                    "Grade does not belong to the nozzle pump station"
            );
        }

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        if (nozzleRepository.existsByCodeAndPumpIdAndIdNot(
                normalizedCode,
                pumpId,
                nozzleId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another nozzle with code "
                            + normalizedCode
                            + " already exists in this pump"
            );
        }

        String normalizedSerialNumber = normalizeIdentifier(requestDTO.getSerialNumber());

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
        nozzle.setGrade(grade);

        Nozzle updatedNozzle =
                nozzleRepository.save(nozzle);

        return nozzleMapper.toResponseDTO(updatedNozzle);
    }

    @Override
    @Transactional
    public NozzleResponseDTO changeStatus(Long nozzleId, NozzleStatusRequestDTO requestDTO) {

        Nozzle nozzle = nozzleRepository.findById(nozzleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Nozzle not found with id: " + nozzleId
                        )
                );

        NozzleStatus currentStatus = nozzle.getNozzleStatus();
        NozzleStatus newStatus = requestDTO.getNozzleStatus();

        if (currentStatus == newStatus) {
            throw new BusinessRuleException(
                    "Nozzle already has status: " + newStatus
            );
        }

        if (newStatus == NozzleStatus.FUELLING) {
            throw new BusinessRuleException(
                    "FUELLING status can only be set when a transaction starts"
            );
        }

        if (currentStatus == NozzleStatus.FUELLING) {
            throw new BusinessRuleException(
                    "Nozzle status cannot be changed while fuelling is in progress"
            );
        }

        nozzle.setNozzleStatus(newStatus);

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