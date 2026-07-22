package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Pump;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PumpRepository extends JpaRepository<Pump, Long> {

    List<Pump> findAllByStationIdOrderByIslandCodeAscCodeAsc(Long stationId);
    boolean existsByCodeAndStationId(String code, Long stationId);
    boolean existsBySerialNumber(String serialNumber);
    boolean existsByCodeAndStationIdAndIdNot(String code, Long stationId, Long pumpId);
    boolean existsBySerialNumberAndIdNot(String serialNumber, Long pumpId);
    boolean existsByStationId(Long stationId);
}
