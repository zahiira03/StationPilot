package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    boolean existsByStationId(Long stationId);
}
