package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Nozzle;
import com.aza.stationmanagement.entities.enums.NozzleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository
public interface NozzleRepository extends JpaRepository<Nozzle, Long> {
    boolean existsByPumpId(Long pumpId);
    boolean existsByCodeAndPumpId(String code, Long pumpId);
    boolean existsBySerialNumber(String serialNumber);
    List<Nozzle> findAllByPumpIdOrderByCodeAsc(Long pumpId);
    boolean existsByCodeAndPumpIdAndIdNot(String code, Long pumpId, Long nozzleId);
    boolean existsBySerialNumberAndIdNot(String serialNumber, Long nozzleId);
    boolean existsByTankGradeIdAndNozzleStatus(Long gradeId, NozzleStatus nozzleStatus);
    boolean existsByTankGradeId(Long gradeId);
    boolean existsByTankId(Long tankId);
    boolean existsByTankIdAndNozzleStatus(Long tankId, NozzleStatus nozzleStatus);
    @Lock(LockModeType.PESSIMISTIC_WRITE) Optional<Nozzle> findWithLockById(Long id);

}
