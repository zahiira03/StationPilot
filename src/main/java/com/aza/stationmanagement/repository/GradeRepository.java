package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GradeRepository extends JpaRepository<Grade, Long> {

    boolean existsByCodeAndTank_Station_Id(String code, Long stationId);
    boolean existsByCodeAndTank_Station_IdAndIdNot(String code, Long stationId, Long gradeId);
    List<Grade> findAllByTank_Station_IdOrderByCodeAsc(Long stationId);
}
