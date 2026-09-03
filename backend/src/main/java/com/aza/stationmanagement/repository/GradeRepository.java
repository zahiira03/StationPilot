package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GradeRepository extends JpaRepository<Grade, Long> {

    boolean existsByCodeAndStationId(String code, Long stationId);
    boolean existsByCodeAndStationIdAndIdNot(String code, Long stationId, Long gradeId);
    List<Grade> findAllByStationIdOrderByCodeAsc(Long stationId);
}
