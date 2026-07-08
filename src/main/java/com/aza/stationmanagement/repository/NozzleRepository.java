package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Nozzle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NozzleRepository extends JpaRepository<Nozzle, Long> {
}
