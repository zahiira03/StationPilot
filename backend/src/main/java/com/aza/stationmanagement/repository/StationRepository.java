package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Station;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface StationRepository extends JpaRepository<Station, Long> {

    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, Long stationId);
    List<Station> findAllByOrderByNameAsc();
    List<Station> findAllByCreatedByIdOrderByNameAsc(Long createdByUserId);
    boolean existsByCreatedById(Long createdByUserId);
    boolean existsByIdAndCreatedById(Long stationId, Long createdByUserId);

}
