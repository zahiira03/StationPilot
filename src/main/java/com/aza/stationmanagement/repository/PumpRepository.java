package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Pump;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PumpRepository extends JpaRepository<Pump, Long> {
}
