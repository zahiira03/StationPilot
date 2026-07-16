package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.pump.PumpRequestDTO;
import com.aza.stationmanagement.dto.pump.PumpResponseDTO;
import com.aza.stationmanagement.entities.Pump;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.PumpMapper;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.service.interfaces.PumpService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PumpServiceImpl implements PumpService {

    private final PumpRepository pumpRepository;
    private final StationRepository stationRepository;
    private final PumpMapper pumpMapper;

    @Override
    @Transactional
    public PumpResponseDTO create(PumpRequestDTO requestDTO) {

        Station station = stationRepository
                .findById(requestDTO.getStationId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Station introuvable avec l'id : "
                                        + requestDTO.getStationId()
                        )
                );


        Pump pump = pumpMapper.toEntity(requestDTO);
        pump.setStation(station);
        Pump savedPump = pumpRepository.save(pump);
        return pumpMapper.toResponseDTO(savedPump);
    }

    @Override
    public PumpResponseDTO findById(Long id) {

        Pump pump = pumpRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pompe introuvable avec l'id : " + id
                        )
                );

        return pumpMapper.toResponseDTO(pump);
    }

    @Override
    public List<PumpResponseDTO> findAll() {

        return pumpRepository.findAll()
                .stream()
                .map(pumpMapper::toResponseDTO)
                .toList();
    }

    @Override
    public List<PumpResponseDTO> findAllByStationId(Long stationId) {

        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException(
                    "Station introuvable avec l'id : " + stationId
            );
        }

        return pumpRepository.findAllByStationId(stationId)
                .stream()
                .map(pumpMapper::toResponseDTO)
                .toList();
    }
}