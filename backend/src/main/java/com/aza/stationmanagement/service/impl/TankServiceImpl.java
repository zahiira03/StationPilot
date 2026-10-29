package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import com.aza.stationmanagement.dto.tank.*;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.*;
import com.aza.stationmanagement.mapper.*;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.TankService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TankServiceImpl implements TankService {
    private static final EnumSet<StockMovementType> MANUAL_TYPES = EnumSet.of(
            StockMovementType.INITIAL_STOCK, StockMovementType.POSITIVE_ADJUSTMENT,
            StockMovementType.NEGATIVE_ADJUSTMENT, StockMovementType.SPILL_OR_LOSS,
            StockMovementType.DRAINING, StockMovementType.RECOVERY);
    private final TankRepository tankRepository;
    private final StationRepository stationRepository;
    private final GradeRepository gradeRepository;
    private final NozzleRepository nozzleRepository;
    private final StockMovementRepository movementRepository;
    private final AppUserRepository appUserRepository;
    private final TankMapper tankMapper;
    private final StockMovementMapper movementMapper;
    private final CurrentUserService currentUserService;
    private final AlertLifecycleService alertLifecycleService;
    private final ReceptionDetailRepository receptionDetailRepository;

    @Override
    @Transactional
    public TankResponseDTO create(TankCreateDTO dto) {
        Station station = stationRepository.findById(dto.getStationId()).orElseThrow(() -> new ResourceNotFoundException("Station not found with id: " + dto.getStationId()));
        currentUserService.requireSameStation(station.getId());
        Grade grade = gradeRepository.findById(dto.getGradeId()).orElseThrow(() -> new ResourceNotFoundException("Grade not found with id: " + dto.getGradeId()));
        if (!grade.getStation().getId().equals(station.getId()))
            throw new BusinessRuleException("Grade and tank must belong to the same station");
        validateThresholds(dto.getCapacity(), dto.getUsableCapacity(), dto.getMinimumOperationalStock(), dto.getCriticalLevel(), dto.getMinimumAlertLevel());
        String code = normalizeIdentifier(dto.getCode());
        if (tankRepository.existsByCodeAndStationId(code, station.getId()))
            throw new ResourceAlreadyExistsException("A tank with code " + code + " already exists in this station");
        Tank tank = tankMapper.toEntity(dto);
        tank.setCode(code);
        tank.setName(dto.getName().trim());
        tank.setStation(station);
        tank.setGrade(grade);
        tank.setCurrentStock(0);
        tank.setStockLevel(TankStockLevel.EMPTY);
        tank.setOperationalStatus(TankOperationalStatus.ACTIVE);
        Tank saved = tankRepository.save(tank);
        alertLifecycleService.synchronizeStockLevel(saved);
        return tankMapper.toResponseDTO(saved);
    }

    @Override
    public TankResponseDTO findById(Long id) {
        return tankMapper.toResponseDTO(requireAccessible(id));
    }

    @Override
    public List<TankResponseDTO> findAllByStation(Long stationId) {
        currentUserService.requireSameStation(stationId);
        if (!stationRepository.existsById(stationId))
            throw new ResourceNotFoundException("Station not found with id: " + stationId);
        return tankRepository.findAllByStationIdOrderByCodeAsc(stationId).stream().map(tankMapper::toResponseDTO).toList();
    }

    @Override
    @Transactional
    public TankResponseDTO update(Long id, TankUpdateDTO dto) {
        Tank tank = requireAccessible(id);
        requireNoActiveReception(id);
        if (!tank.getStation().getId().equals(dto.getStationId()))
            throw new BusinessRuleException("A tank cannot be moved to another station");
        validateThresholds(dto.getCapacity(), dto.getUsableCapacity(), dto.getMinimumOperationalStock(), dto.getCriticalLevel(), dto.getMinimumAlertLevel());
        if (dto.getUsableCapacity() < tank.getCurrentStock())
            throw new BusinessRuleException("Usable capacity cannot be lower than current stock");
        String code = normalizeIdentifier(dto.getCode());
        if (tankRepository.existsByCodeAndStationIdAndIdNot(code, dto.getStationId(), id))
            throw new ResourceAlreadyExistsException("Another tank with code " + code + " already exists in this station");
        Grade grade = gradeRepository.findById(dto.getGradeId()).orElseThrow(() -> new ResourceNotFoundException("Grade not found with id: " + dto.getGradeId()));
        if (!grade.getStation().getId().equals(tank.getStation().getId()))
            throw new BusinessRuleException("Grade and tank must belong to the same station");
        if (!tank.getGrade().getId().equals(grade.getId())) {
            if (tank.getCurrentStock() != 0 || tank.getOperationalStatus() == TankOperationalStatus.ACTIVE || nozzleRepository.existsByTankIdAndNozzleStatus(id, NozzleStatus.IDLE))
                throw new BusinessRuleException("Grade can only be changed on an empty, inactive tank without active nozzles");
            tank.setGrade(grade);
        }
        tankMapper.updateEntity(dto, tank);
        tank.setCode(code);
        tank.setName(dto.getName().trim());
        recalculateLevel(tank);
        Tank saved = tankRepository.save(tank);
        alertLifecycleService.synchronizeStockLevel(saved);
        return tankMapper.toResponseDTO(saved);
    }

    @Override
    @Transactional
    public TankResponseDTO changeStatus(Long id, TankOperationalStatus status) {
        Tank tank = requireAccessible(id);
        requireNoActiveReception(id);
        if (tank.getOperationalStatus() == status)
            throw new BusinessRuleException("Tank already has status: " + status);
        tank.setOperationalStatus(status);
        return tankMapper.toResponseDTO(tankRepository.save(tank));
    }

    @Override
    @Transactional
    public StockMovementResponseDTO recordStockOperation(Long id, TankStockOperationDTO dto) {
        if (!MANUAL_TYPES.contains(dto.getMovementType()))
            throw new BusinessRuleException("This movement type cannot be recorded manually");
        requireRoleFor(dto.getMovementType());
        Tank tank = requireLockedAccessible(id);
        requireNoActiveReception(id);
        String operationKey = dto.getOperationKey().trim();
        List<StockMovement> existing = movementRepository.findAllByOperationKeyOrderByIdAsc(operationKey);
        if (!existing.isEmpty()) {
            StockMovement movement = existing.getFirst();
            if (existing.size() != 1 || movement.getTank() == null || !movement.getTank().getId().equals(id)
                    || movement.getMovementType() != dto.getMovementType())
                throw new BusinessRuleException("Operation key is already used by another stock operation");
            return movementMapper.toResponseDTO(movement);
        }
        if (dto.getMovementType() == StockMovementType.INITIAL_STOCK && (tank.getCurrentStock() != 0 || movementRepository.existsByTankId(id)))
            throw new BusinessRuleException("Initial stock can only be recorded once on an unused empty tank");
        double signed = isIncoming(dto.getMovementType()) ? dto.getQuantity() : -dto.getQuantity();
        return movementMapper.toResponseDTO(applyMovement(tank, dto.getMovementType(), signed, operationKey, dto.getReference(), dto.getReason(), currentUser()));
    }

    @Override
    @Transactional
    public List<StockMovementResponseDTO> transfer(TankTransferDTO dto) {
        currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        if (dto.getSourceTankId().equals(dto.getDestinationTankId()))
            throw new BusinessRuleException("Source and destination tanks must be different");
        Long first = Math.min(dto.getSourceTankId(), dto.getDestinationTankId());
        Long second = Math.max(dto.getSourceTankId(), dto.getDestinationTankId());
        Tank firstTank = requireLockedAccessible(first);
        Tank secondTank = requireLockedAccessible(second);
        Tank source = firstTank.getId().equals(dto.getSourceTankId()) ? firstTank : secondTank;
        Tank destination = source == firstTank ? secondTank : firstTank;
        requireNoActiveReception(source.getId());
        requireNoActiveReception(destination.getId());
        String operationKey = dto.getOperationKey().trim();
        List<StockMovement> existing = movementRepository.findAllByOperationKeyOrderByIdAsc(operationKey);
        if (!existing.isEmpty())
            return existingTransfer(existing, source.getId(), destination.getId());
        if (!source.getStation().getId().equals(destination.getStation().getId()))
            throw new BusinessRuleException("Transfers between stations are not supported");
        if (!source.getGrade().getId().equals(destination.getGrade().getId()))
            throw new BusinessRuleException("Both tanks must contain the same grade");
        if (source.getOperationalStatus() == TankOperationalStatus.OUT_OF_SERVICE || destination.getOperationalStatus() == TankOperationalStatus.OUT_OF_SERVICE)
            throw new BusinessRuleException("An out-of-service tank cannot participate in a transfer");
        if (source.getCurrentStock() < dto.getQuantity())
            throw new InsufficientStockException("Source tank contains " + source.getCurrentStock() + " L; requested transfer is " + dto.getQuantity() + " L");
        if (destination.getCurrentStock() + dto.getQuantity() > destination.getUsableCapacity())
            throw new BusinessRuleException("Transfer would exceed destination usable capacity of " + destination.getUsableCapacity() + " L");
        String reference = "TRANSFER-" + UUID.randomUUID();
        AppUser user = currentUser();
        StockMovement out = applyMovement(source, StockMovementType.TRANSFER_OUT, -dto.getQuantity(), operationKey, reference, dto.getReason(), user);
        StockMovement in = applyMovement(destination, StockMovementType.TRANSFER_IN, dto.getQuantity(), operationKey, reference, dto.getReason(), user);
        return List.of(movementMapper.toResponseDTO(out), movementMapper.toResponseDTO(in));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Tank tank = requireAccessible(id);
        if (tank.getCurrentStock() != 0 || nozzleRepository.existsByTankId(id) || movementRepository.existsByTankId(id)
                || !tank.getTankMeasures().isEmpty() || !tank.getReceptionDetails().isEmpty() || !tank.getAlerts().isEmpty())
            throw new BusinessRuleException("Tank has history or dependencies; set it OUT_OF_SERVICE instead");
        tankRepository.delete(tank);
    }

    private StockMovement applyMovement(Tank tank, StockMovementType type, double quantity, String operationKey, String reference, String reason, AppUser user) {
        double before = tank.getCurrentStock(), after = before + quantity;
        if (after < 0)
            throw new InsufficientStockException("Tank contains " + before + " L; requested output is " + Math.abs(quantity) + " L");
        if (after > tank.getUsableCapacity())
            throw new BusinessRuleException("Movement would exceed usable capacity of " + tank.getUsableCapacity() + " L");
        tank.setCurrentStock(after);
        recalculateLevel(tank);
        tankRepository.save(tank);
        alertLifecycleService.synchronizeStockLevel(tank);
        StockMovement m = new StockMovement();
        m.setTank(tank);
        m.setStation(tank.getStation());
        m.setPerformedBy(user);
        m.setMovementType(type);
        m.setQuantity(quantity);
        m.setStockBefore(before);
        m.setStockAfter(after);
        m.setOperationKey(operationKey);
        m.setReference(reference);
        m.setReason(reason.trim());
        m.setCreatedAt(LocalDateTime.now());
        return movementRepository.save(m);
    }

    private void requireRoleFor(StockMovementType type) {
        if (type == StockMovementType.INITIAL_STOCK || type == StockMovementType.POSITIVE_ADJUSTMENT
                || type == StockMovementType.NEGATIVE_ADJUSTMENT) {
            currentUserService.requireAnyRole("ADMIN");
        } else {
            currentUserService.requireAnyRole("ADMIN", "OPERATOR");
        }
    }

    private List<StockMovementResponseDTO> existingTransfer(List<StockMovement> existing, Long sourceId, Long destinationId) {
        boolean valid = existing.size() == 2
                && existing.stream().anyMatch(m -> m.getTank() != null && m.getTank().getId().equals(sourceId)
                    && m.getMovementType() == StockMovementType.TRANSFER_OUT)
                && existing.stream().anyMatch(m -> m.getTank() != null && m.getTank().getId().equals(destinationId)
                    && m.getMovementType() == StockMovementType.TRANSFER_IN);
        if (!valid)
            throw new BusinessRuleException("Operation key is already used by another stock operation");
        return existing.stream().map(movementMapper::toResponseDTO).toList();
    }

    private boolean isIncoming(StockMovementType type) {
        return type == StockMovementType.INITIAL_STOCK || type == StockMovementType.POSITIVE_ADJUSTMENT || type == StockMovementType.RECOVERY;
    }

    private void recalculateLevel(Tank t) {
        double s = t.getCurrentStock();
        t.setStockLevel(s == 0 ? TankStockLevel.EMPTY : s <= t.getMinimumOperationalStock() ? TankStockLevel.UNAVAILABLE : s <= t.getCriticalLevel() ? TankStockLevel.CRITICAL : s <= t.getMinimumAlertLevel() ? TankStockLevel.LOW : TankStockLevel.NORMAL);
    }

    private void validateThresholds(double capacity, double usable, double minimum, double critical, double alert) {
        if (!(minimum >= 0 && minimum < critical && critical < alert && alert < usable && usable <= capacity))
            throw new BusinessRuleException("Required order: 0 <= minimumOperationalStock < criticalLevel < minimumAlertLevel < usableCapacity <= capacity");
    }

    private Tank requireAccessible(Long id) {
        Tank t = tankRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tank not found with id: " + id));
        currentUserService.requireSameStation(t.getStation().getId());
        return t;
    }

    private Tank requireLockedAccessible(Long id) {
        Tank t = tankRepository.findWithLockById(id).orElseThrow(() -> new ResourceNotFoundException("Tank not found with id: " + id));
        currentUserService.requireSameStation(t.getStation().getId());
        return t;
    }

    private AppUser currentUser() {
        return appUserRepository.findById(currentUserService.userId()).orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private void requireNoActiveReception(Long tankId) {
        if (receptionDetailRepository.existsByTankIdAndDeliveryReceiptDeliveryStatusIn(
                tankId, EnumSet.of(DeliveryStatus.IN_RECEPTION, DeliveryStatus.PENDING_VALIDATION)))
            throw new BusinessRuleException("Tank is locked by an active fuel reception");
    }
}
