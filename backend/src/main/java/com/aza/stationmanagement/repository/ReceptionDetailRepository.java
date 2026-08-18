package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.ReceptionDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReceptionDetailRepository extends JpaRepository<ReceptionDetail, Long> {
}
