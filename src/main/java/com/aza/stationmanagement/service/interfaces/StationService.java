package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.station.StationCreateDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;
import com.aza.stationmanagement.dto.station.StationUpdateDTO;

import java.util.List;

public interface StationService {

    StationResponseDTO create(StationCreateDTO requestDTO);
    StationResponseDTO findById(Long stationId);
    List<StationResponseDTO> findAll();
    StationResponseDTO update(Long stationId, StationUpdateDTO requestDTO);
    void delete(Long stationId);
}