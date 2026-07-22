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
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PumpServiceImpl implements PumpService {

    private final PumpRepository pumpRepository;
    private final StationRepository stationRepository;
    private final PumpMapper pumpMapper;
    private final NozzleRepository nozzleRepository;

    @Override
    @Transactional
    public PumpResponseDTO create(Long stationId,PumpRequestDTO requestDTO) {

        Station station = stationRepository
                .findById(stationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Station not found with id: "
                                        + stationId
                        )
                );

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        if(pumpRepository.existsByCodeAndStationId(normalizedCode,station.getId())){
            throw new ResourceAlreadyExistsException("A pump with code "
                    + normalizedCode + " already exists in this station");
        }

        String normalizedSerialNumber = normalizeIdentifier(requestDTO.getSerialNumber());


        if (normalizedSerialNumber != null
                && pumpRepository.existsBySerialNumber(normalizedSerialNumber)) {

            throw new ResourceAlreadyExistsException(
                    "A pump with serial number "
                            + normalizedSerialNumber
                            + " already exists"
            );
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
    public PumpResponseDTO findById(Long id) {

        Pump pump = pumpRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pump not found with id:" + id
                        )
                );

        return pumpMapper.toResponseDTO(pump);
    }


    @Override
    public List<IslandPumpsResponseDTO> findAllByStationGroupedByIsland(Long stationId) {

        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException(
                    "Station not found with id:" + stationId
            );
        }

        return pumpRepository
                .findAllByStationIdOrderByIslandCodeAscCodeAsc(stationId)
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
    public PumpResponseDTO update(Long pumpId, PumpRequestDTO requestDTO) {

        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pump not found with id: " + pumpId
                        )
                );


        String normalizedCode =
                normalizeIdentifier(requestDTO.getCode());

        String normalizedSerialNumber =
                normalizeIdentifier(requestDTO.getSerialNumber());

        String normalizedIsland =
                normalizeIdentifier(requestDTO.getIslandCode());

        Long stationId = pump.getStation().getId();


        if (pumpRepository.existsByCodeAndStationIdAndIdNot(
                normalizedCode,
                stationId,
                pumpId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another pump with code "
                            + normalizedCode
                            + " already exists in this station"
            );
        }


        if (pumpRepository.existsBySerialNumberAndIdNot(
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

        Pump updatedPump = pumpRepository.save(pump);


        return pumpMapper.toResponseDTO(updatedPump);
    }

    @Override
    @Transactional
    public PumpSummaryResponseDTO changeStatus(
            Long pumpId,
            PumpStatusRequestDTO pumpStatusRequestDTO
    ) {
        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pump not found with id: " + pumpId
                        )
                );

        PumpStatus newStatus = pumpStatusRequestDTO.getPumpStatus();


        if (pump.getPumpStatus() == newStatus) {
            throw new BusinessRuleException(
                    "Pump already has status: " + newStatus
            );
        }

        pump.setPumpStatus(newStatus);

        return pumpMapper.toSummaryResponseDTO(pump);
    }

    @Override
    @Transactional
    public void delete(Long pumpId) {

        Pump pump = pumpRepository.findById(pumpId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pump not found with id: " + pumpId
                        )
                );

        if (nozzleRepository.existsByPumpId(pumpId)) {
            throw new BusinessRuleException(
                    "Pump cannot be deleted because it has associated nozzles"
            );
        }

        if (pump.getTotalDispensedVolume() > 0.0) {
            throw new BusinessRuleException(
                    "Pump cannot be deleted because it has distribution history. "
                            + "Set the pump status to INACTIVE instead"
            );
        }

        pumpRepository.delete(pump);
    }

}
