package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Nozzle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NozzleRepository extends JpaRepository<Nozzle, Long> {
    boolean existsByPumpId(Long pumpId);
    boolean existsByCodeAndPumpId(String code, Long pumpId);
    boolean existsBySerialNumber(String serialNumber);
    List<Nozzle> findAllByPumpIdOrderByCodeAsc(Long pumpId);
    boolean existsByCodeAndPumpIdAndIdNot(String code, Long pumpId, Long nozzleId);
    boolean existsBySerialNumberAndIdNot(String serialNumber, Long nozzleId);

}
