package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.station.StationRequestDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;

import java.util.List;

public interface StationService {

    StationResponseDTO create(
            StationRequestDTO requestDTO
    );

    StationResponseDTO findById(
            Long stationId
    );

    List<StationResponseDTO> findAll();

    StationResponseDTO update(
            Long stationId,
            StationRequestDTO requestDTO
    );

    void delete(
            Long stationId
    );
}