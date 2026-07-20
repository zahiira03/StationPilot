package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GradeRepository extends JpaRepository<Grade, Long> {
    boolean existsByCodeIgnoreCase(String code);
    List<Grade> findAllByTank_Station_Id(Long stationId);
}
