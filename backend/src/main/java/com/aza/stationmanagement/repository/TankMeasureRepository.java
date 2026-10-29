package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.TankMeasure;
import com.aza.stationmanagement.entities.enums.TankMeasureStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TankMeasureRepository extends JpaRepository<TankMeasure, Long> {
    Optional<TankMeasure> findFirstByTankIdAndMeasureStatusOrderByMeasuredAtDescIdDesc(
            Long tankId, TankMeasureStatus status);
    Page<TankMeasure> findAllByTankIdOrderByMeasuredAtDesc(Long tankId, Pageable pageable);
}
