package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Tank;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TankRepository extends JpaRepository<Tank, Long> {
    boolean existsByStationId(Long stationId);
}
