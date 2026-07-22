package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.Pump;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NozzleRepository extends JpaRepository<Nozzle, Long> {
    List<Nozzle> findByPump(Pump pump);
    boolean existsByPumpId(Long pumpId);
}
