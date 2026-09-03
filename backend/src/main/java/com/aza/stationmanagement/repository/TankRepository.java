package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Tank;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface TankRepository extends JpaRepository<Tank, Long> {
    boolean existsByStationId(Long stationId);
    boolean existsByCodeAndStationId(String code, Long stationId);
    boolean existsByCodeAndStationIdAndIdNot(String code, Long stationId, Long tankId);
    List<Tank> findAllByStationIdOrderByCodeAsc(Long stationId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Tank> findWithLockById(Long id);
}
