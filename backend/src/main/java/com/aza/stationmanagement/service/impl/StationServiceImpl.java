package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.station.StationCreateDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;
import com.aza.stationmanagement.dto.station.StationUpdateDTO;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.StationMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TankRepository;
import com.aza.stationmanagement.service.interfaces.StationService;
import com.aza.stationmanagement.security.CurrentUserService;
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
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public StationResponseDTO create(StationCreateDTO requestDTO) {
        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        if (stationRepository.existsByCode(normalizedCode)) {
            throw new ResourceAlreadyExistsException("A station with code " + normalizedCode + " already exists");
        }

        Station station = stationMapper.toEntity(requestDTO);

        AppUser creator = appUserRepository.findById(currentUserService.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user was not found"));

        station.setCode(normalizedCode);
        station.setName(requestDTO.getName().trim());
        station.setCreatedBy(creator);

        Station savedStation = stationRepository.save(station);

        return stationMapper.toResponseDTO(savedStation);
    }

    @Override
    public StationResponseDTO findById(Long stationId) {

        Station station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Station not found with id: " + stationId));
        requireStationAccess(station);

        return stationMapper.toResponseDTO(station);
    }

    @Override
    public List<StationResponseDTO> findAll() {
        return stationRepository.findAllByCreatedByIdOrderByNameAsc(currentUserService.userId())
                .stream()
                .map(stationMapper::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public StationResponseDTO update(Long stationId, StationUpdateDTO requestDTO) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Station not found with id: " + stationId));
        requireCreatedByCurrentAdmin(station);

        String normalizedCode = normalizeIdentifier(requestDTO.getCode());

        if (stationRepository.existsByCodeAndIdNot(normalizedCode, stationId)) {
            throw new ResourceAlreadyExistsException("Another station with code " + normalizedCode + " already exists");
        }

        stationMapper.updateEntity(requestDTO, station);

        station.setCode(normalizedCode);
        station.setName(requestDTO.getName().trim());

        Station updatedStation = stationRepository.save(station);

        return stationMapper.toResponseDTO(updatedStation);
    }

    @Override
    @Transactional
    public void delete(
            Long stationId
    ) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Station not found with id: " + stationId));
        requireCreatedByCurrentAdmin(station);

        if (tankRepository.existsByStationId(stationId)) {
            throw new BusinessRuleException("Station cannot be deleted because it contains tanks");
        }

        if (pumpRepository.existsByStationId(stationId)) {
            throw new BusinessRuleException("Station cannot be deleted because it contains pumps");
        }

        if (appUserRepository.existsByStationId(stationId)) {
            throw new BusinessRuleException("Station cannot be deleted because users are assigned to it");
        }

        stationRepository.delete(station);
    }

    private void requireStationAccess(Station station) {
        if (currentUserService.isAdmin()) {
            requireCreatedByCurrentAdmin(station);
            return;
        }
        currentUserService.requireSameStation(station.getId());
    }

    private void requireCreatedByCurrentAdmin(Station station) {
        if (station.getCreatedBy() == null
                || !station.getCreatedBy().getId().equals(currentUserService.userId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only manage stations that you created");
        }
    }
}
