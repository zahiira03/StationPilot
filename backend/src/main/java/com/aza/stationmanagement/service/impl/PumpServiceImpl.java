package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.pump.*;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.enums.PumpStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.PumpMapper;
import com.aza.stationmanagement.repository.NozzleRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.service.interfaces.PumpService;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
public class PumpServiceImpl implements PumpService {

    private final PumpRepository pumpRepository;
    private final StationRepository stationRepository;
    private final PumpMapper pumpMapper;
    private final NozzleRepository nozzleRepository;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public PumpResponseDTO create(PumpCreateDTO requestDTO) {
        Station station = stationRepository.findById(requestDTO.getStationId()).orElseThrow(() ->
                        new ResourceNotFoundException("Station not found with id: " + requestDTO.getStationId()));
        currentUserService.requireSameStation(station.getId());

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        if(pumpRepository.existsByCodeAndStationId(normalizedCode,station.getId())){
            throw new ResourceAlreadyExistsException("A pump with code " + normalizedCode + " already exists in this station");
        }

        String normalizedSerialNumber = normalizeIdentifier(requestDTO.getSerialNumber());

        if (normalizedSerialNumber != null && pumpRepository.existsBySerialNumber(normalizedSerialNumber)) {
            throw new ResourceAlreadyExistsException("A pump with serial number " + normalizedSerialNumber + " already exists");
        }

        String normalizedIsland = normalizeIdentifier(requestDTO.getIslandCode());

        Pump pump = pumpMapper.toEntity(requestDTO);
        pump.setStation(station);
        pump.setCode(normalizedCode);
        pump.setSerialNumber(normalizedSerialNumber);
        pump.setIslandCode(normalizedIsland);
        pump.setTotalDispensedVolume(0.0);
        pump.setPumpStatus(PumpStatus.INACTIVE);

        Pump savedPump = pumpRepository.save(pump);
        return pumpMapper.toResponseDTO(savedPump);
    }

    @Override
    public PumpResponseDTO findById(Long pumpId) {
        Pump pump = pumpRepository.findById(pumpId).orElseThrow(() ->
                        new ResourceNotFoundException("Pump not found with id:" + pumpId));
        currentUserService.requireSameStation(pump.getStation().getId());

        return pumpMapper.toResponseDTO(pump);
    }

    @Override
    public List<IslandPumpsResponseDTO> findAllByStationGroupedByIsland(Long stationId) {
        currentUserService.requireSameStation(stationId);
        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Station not found with id:" + stationId);
        }

        return pumpRepository.findAllByStationIdOrderByIslandCodeAscCodeAsc(stationId)
                .stream()
                .collect(Collectors.groupingBy(
                        Pump::getIslandCode,
                        LinkedHashMap::new,
                        Collectors.mapping(
                                pumpMapper::toSummaryResponseDTO,
                                Collectors.toList()
                        )
                ))
                .entrySet()
                .stream()
                .map(entry -> new IslandPumpsResponseDTO(
                        entry.getKey(),
                        entry.getValue()
                ))
                .toList();
    }

    @Override
    @Transactional
    public PumpResponseDTO update(
            Long pumpId,
            PumpUpdateDTO requestDTO) {

        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pump not found with id: " + pumpId
                        )
                );
        currentUserService.requireSameStation(pump.getStation().getId());

        Station targetStation = stationRepository
                .findById(requestDTO.getStationId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Station not found with id: "
                                        + requestDTO.getStationId()
                        )
                );
        currentUserService.requireSameStation(targetStation.getId());

        boolean stationChanged =
                !pump.getStation().getId()
                        .equals(targetStation.getId());

        if (stationChanged) {

            if (pump.getPumpStatus() != PumpStatus.INACTIVE) {
                throw new BusinessRuleException(
                        "Pump must be inactive before being moved to another station"
                );
            }

            if (nozzleRepository.existsByPumpId(pumpId)) {
                throw new BusinessRuleException(
                        "Pump cannot be moved to another station because it has associated nozzles"
                );
            }

            if (Double.compare(
                    pump.getTotalDispensedVolume(),
                    0.0
            ) > 0) {
                throw new BusinessRuleException(
                        "Pump cannot be moved to another station because it has dispensing history"
                );
            }
        }

        String normalizedCode =
                normalizeIdentifier(requestDTO.getCode());

        String normalizedSerialNumber =
                normalizeIdentifier(requestDTO.getSerialNumber());

        String normalizedIsland =
                normalizeIdentifier(requestDTO.getIslandCode());

        if (pumpRepository.existsByCodeAndStationIdAndIdNot(
                normalizedCode,
                targetStation.getId(),
                pumpId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another pump with code "
                            + normalizedCode
                            + " already exists in the target station"
            );
        }

        if (normalizedSerialNumber != null
                && pumpRepository.existsBySerialNumberAndIdNot(
                normalizedSerialNumber,
                pumpId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another pump with serial number "
                            + normalizedSerialNumber
                            + " already exists"
            );
        }

        pumpMapper.updateEntity(requestDTO, pump);

        pump.setCode(normalizedCode);
        pump.setSerialNumber(normalizedSerialNumber);
        pump.setIslandCode(normalizedIsland);
        pump.setStation(targetStation);

        Pump updatedPump = pumpRepository.save(pump);

        return pumpMapper.toResponseDTO(updatedPump);
    }

    @Override
    @Transactional
    public PumpResponseDTO changeStatus(Long pumpId,  PumpStatus status) {
        Pump pump = pumpRepository.findById(pumpId).orElseThrow(() -> new ResourceNotFoundException("Pump not found with id: " + pumpId));
        currentUserService.requireSameStation(pump.getStation().getId());


        if (pump.getPumpStatus() == status) {
            throw new BusinessRuleException("Pump already has status: " + status);
        }

        pump.setPumpStatus(status);
        pumpRepository.save(pump);
        return pumpMapper.toResponseDTO(pump);
    }

    @Override
    @Transactional
    public void delete(Long pumpId) {
        Pump pump = pumpRepository.findById(pumpId).orElseThrow(() -> new ResourceNotFoundException("Pump not found with id: " + pumpId));
        currentUserService.requireSameStation(pump.getStation().getId());

        if (nozzleRepository.existsByPumpId(pumpId)) {
            throw new BusinessRuleException(
                    "Pump cannot be deleted because it has associated nozzles"
            );
        }

        if (pump.getTotalDispensedVolume() > 0.0) {
            throw new BusinessRuleException("Pump cannot be deleted because it has distribution history. "
                            + "Set the pump status to INACTIVE instead"
            );
        }

        pumpRepository.delete(pump);
    }

}
