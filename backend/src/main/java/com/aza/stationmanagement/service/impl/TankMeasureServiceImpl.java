package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.tankmeasure.TankMeasureCreateDTO;
import com.aza.stationmanagement.dto.tankmeasure.TankMeasureResponseDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.TankMeasure;
import com.aza.stationmanagement.entities.Alert;
import com.aza.stationmanagement.entities.enums.AlertStatus;
import com.aza.stationmanagement.entities.enums.TankMeasureStatus;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.mapper.TankMeasureMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.TankMeasureRepository;
import com.aza.stationmanagement.repository.TankRepository;
import com.aza.stationmanagement.repository.AlertRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.TankMeasureService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TankMeasureServiceImpl implements TankMeasureService {
    private final TankRepository tankRepository;
    private final TankMeasureRepository tankMeasureRepository;
    private final AppUserRepository appUserRepository;
    private final TankMeasureMapper tankMeasureMapper;
    private final CurrentUserService currentUserService;
    private final AlertLifecycleService alertLifecycleService;
    private final AlertRepository alertRepository;

    @Override
    @Transactional
    public TankMeasureResponseDTO create(Long tankId, TankMeasureCreateDTO dto) {
        currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        Tank tank = tankRepository.findWithLockById(tankId)
                .orElseThrow(() -> new ResourceNotFoundException("Tank not found with id: " + tankId));
        currentUserService.requireSameStation(tank.getStation().getId());
        if(!Double.isFinite(dto.getMeasuredStock()) || dto.getMeasuredStock()<0
            || (dto.getTemperature()!=null && !Double.isFinite(dto.getTemperature()))
            || (dto.getWaterLevel()!=null && (!Double.isFinite(dto.getWaterLevel()) || dto.getWaterLevel()<0 || dto.getWaterLevel()>dto.getMeasuredStock())))
            throw new BusinessRuleException("Measure values must be finite and water volume must not exceed measured stock");
        if (dto.getMeasuredStock() > tank.getCapacity())
            throw new BusinessRuleException("Measured stock cannot exceed tank capacity of " + tank.getCapacity() + " L");
        AppUser user = appUserRepository.findById(currentUserService.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        TankMeasure measure = new TankMeasure();
        measure.setTank(tank);
        measure.setMeasuredStock(dto.getMeasuredStock());
        measure.setTheoreticalStock(tank.getCurrentStock());
        measure.setDifference(dto.getMeasuredStock() - tank.getCurrentStock());
        measure.setTemperature(dto.getTemperature());
        measure.setWaterLevel(dto.getWaterLevel());
        measure.setRemark(trimToNull(dto.getRemark()));
        measure.setMeasuredAt(LocalDateTime.now());
        measure.setPerformedBy(user);
        measure.setMeasureStatus(TankMeasureStatus.VALID);
        TankMeasure saved = tankMeasureRepository.save(measure);
        alertLifecycleService.detectDiscrepancy(saved);
        alertLifecycleService.detectEnvironmentalAnomalies(saved);
        return tankMeasureMapper.toResponseDTO(saved);
    }

    @Override
    public TankMeasureResponseDTO findLatest(Long tankId) {
        currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        Tank tank = requireAccessibleTank(tankId);
        return tankMeasureRepository.findFirstByTankIdAndMeasureStatusOrderByMeasuredAtDescIdDesc(
                        tank.getId(), TankMeasureStatus.VALID)
                .map(tankMeasureMapper::toResponseDTO)
                .orElseThrow(() -> new ResourceNotFoundException("No measure found for tank id: " + tankId));
    }

    @Override
    public Page<TankMeasureResponseDTO> findHistory(Long tankId, Pageable pageable) {
        currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        Tank tank = requireAccessibleTank(tankId);
        return tankMeasureRepository.findAllByTankIdOrderByMeasuredAtDesc(tank.getId(), pageable)
                .map(tankMeasureMapper::toResponseDTO);
    }

    @Override
    @Transactional
    public TankMeasureResponseDTO invalidate(Long tankId, Long measureId, String reason) {
        currentUserService.requireAnyRole("ADMIN");
        Tank tank = requireAccessibleTank(tankId);
        TankMeasure measure = tankMeasureRepository.findById(measureId)
                .orElseThrow(() -> new ResourceNotFoundException("Tank measure not found with id: " + measureId));
        if (!measure.getTank().getId().equals(tank.getId()))
            throw new BusinessRuleException("Measure does not belong to the specified tank");
        if (measure.getMeasureStatus() == TankMeasureStatus.INVALIDATED)
            throw new BusinessRuleException("Tank measure is already invalidated");
        AppUser user = appUserRepository.findById(currentUserService.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        measure.setMeasureStatus(TankMeasureStatus.INVALIDATED);
        measure.setInvalidatedAt(LocalDateTime.now());
        measure.setInvalidatedBy(user);
        measure.setInvalidationReason(reason.trim());
        TankMeasure saved = tankMeasureRepository.save(measure);
        alertRepository.findAllBySourceMeasureIdAndAlertStatusIn(
                        measureId, EnumSet.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED))
                .forEach(alert -> resolveInvalidMeasureAlert(alert, user));
        return tankMeasureMapper.toResponseDTO(saved);
    }

    private void resolveInvalidMeasureAlert(Alert alert, AppUser user) {
        alert.setAlertStatus(AlertStatus.RESOLVED);
        alert.setResolvedAt(LocalDateTime.now());
        alert.setResolvedBy(user);
        alert.setResolutionComment("RÃ©solution automatique : mesure source invalidÃ©e");
        alertRepository.save(alert);
    }

    private Tank requireAccessibleTank(Long tankId) {
        Tank tank = tankRepository.findById(tankId)
                .orElseThrow(() -> new ResourceNotFoundException("Tank not found with id: " + tankId));
        currentUserService.requireSameStation(tank.getStation().getId());
        return tank;
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
