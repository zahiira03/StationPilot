package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.station.StationRequestDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.StationMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TankRepository;
import com.aza.stationmanagement.service.interfaces.StationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StationServiceImpl implements StationService {

    private final StationRepository stationRepository;
    private final TankRepository tankRepository;
    private final PumpRepository pumpRepository;
    private final AppUserRepository appUserRepository;
    private final StationMapper stationMapper;

    @Override
    @Transactional
    public StationResponseDTO create(
            StationRequestDTO requestDTO
    ) {
        String normalizedCode =
                normalizeIdentifier(requestDTO.getCode());

        if (stationRepository.existsByCode(normalizedCode)) {
            throw new ResourceAlreadyExistsException(
                    "A station with code "
                            + normalizedCode
                            + " already exists"
            );
        }

        Station station = stationMapper.toEntity(requestDTO);

        station.setCode(normalizedCode);
        station.setName(requestDTO.getName().trim());

        Station savedStation =
                stationRepository.save(station);

        return stationMapper.toResponseDTO(savedStation);
    }

    @Override
    public StationResponseDTO findById(
            Long stationId
    ) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Station not found with id: " + stationId
                        )
                );

        return stationMapper.toResponseDTO(station);
    }

    @Override
    public List<StationResponseDTO> findAll() {
        return stationRepository
                .findAllByOrderByNameAsc()
                .stream()
                .map(stationMapper::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public StationResponseDTO update(
            Long stationId,
            StationRequestDTO requestDTO
    ) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Station not found with id: " + stationId
                        )
                );

        String normalizedCode =
                normalizeIdentifier(requestDTO.getCode());

        if (stationRepository.existsByCodeAndIdNot(
                normalizedCode,
                stationId
        )) {
            throw new ResourceAlreadyExistsException(
                    "Another station with code "
                            + normalizedCode
                            + " already exists"
            );
        }

        stationMapper.updateEntity(requestDTO, station);

        station.setCode(normalizedCode);
        station.setName(requestDTO.getName().trim());

        Station updatedStation =
                stationRepository.save(station);

        return stationMapper.toResponseDTO(updatedStation);
    }

    @Override
    @Transactional
    public void delete(
            Long stationId
    ) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Station not found with id: " + stationId
                        )
                );

        if (tankRepository.existsByStationId(stationId)) {
            throw new BusinessRuleException(
                    "Station cannot be deleted because it contains tanks"
            );
        }

        if (pumpRepository.existsByStationId(stationId)) {
            throw new BusinessRuleException(
                    "Station cannot be deleted because it contains pumps"
            );
        }

        if (appUserRepository.existsByStationId(stationId)) {
            throw new BusinessRuleException(
                    "Station cannot be deleted because users are assigned to it"
            );
        }

        stationRepository.delete(station);
    }
}