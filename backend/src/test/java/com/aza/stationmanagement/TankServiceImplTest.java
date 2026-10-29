package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.stockmovement.StockMovementResponseDTO;
import com.aza.stationmanagement.dto.tank.TankCreateDTO;
import com.aza.stationmanagement.dto.tank.TankStockOperationDTO;
import com.aza.stationmanagement.dto.tank.TankTransferDTO;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.*;
import com.aza.stationmanagement.mapper.*;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.AlertLifecycleService;
import com.aza.stationmanagement.service.impl.TankServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TankServiceImplTest {
    @Mock TankRepository tankRepository;
    @Mock StationRepository stationRepository;
    @Mock GradeRepository gradeRepository;
    @Mock NozzleRepository nozzleRepository;
    @Mock StockMovementRepository movementRepository;
    @Mock AppUserRepository appUserRepository;
    @Mock TankMapper tankMapper;
    @Mock StockMovementMapper movementMapper;
    @Mock CurrentUserService currentUserService;
    @Mock AlertLifecycleService alertLifecycleService;
    @Mock ReceptionDetailRepository receptionDetailRepository;
    @InjectMocks TankServiceImpl service;

    private Station station;
    private Grade grade;
    private Tank tank;
    private AppUser user;

    @BeforeEach
    void setUp() {
        station = new Station(); station.setId(1L);
        grade = new Grade(); grade.setId(2L); grade.setStation(station);
        tank = tank(3L, station, grade, 0);
        user = new AppUser(); user.setId(9L);
    }

    @Test
    void createsEmptyActiveTank() {
        TankCreateDTO dto = validCreateDTO();
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));
        when(gradeRepository.findById(2L)).thenReturn(Optional.of(grade));
        when(tankMapper.toEntity(dto)).thenReturn(tank);
        when(tankRepository.save(tank)).thenReturn(tank);

        service.create(dto);

        assertEquals(0, tank.getCurrentStock());
        assertEquals(TankStockLevel.EMPTY, tank.getStockLevel());
        assertEquals(TankOperationalStatus.ACTIVE, tank.getOperationalStatus());
        verify(tankRepository).save(tank);
    }

    @Test
    void rejectsInvalidThresholdOrder() {
        TankCreateDTO dto = validCreateDTO();
        dto.setCriticalLevel(600.0);
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));
        when(gradeRepository.findById(2L)).thenReturn(Optional.of(grade));
        assertThrows(BusinessRuleException.class, () -> service.create(dto));
        verify(tankRepository, never()).save(any());
    }

    @Test
    void rejectsGradeFromAnotherStation() {
        Station other = new Station(); other.setId(99L); grade.setStation(other);
        TankCreateDTO dto = validCreateDTO();
        when(stationRepository.findById(1L)).thenReturn(Optional.of(station));
        when(gradeRepository.findById(2L)).thenReturn(Optional.of(grade));
        assertThrows(BusinessRuleException.class, () -> service.create(dto));
    }

    @Test
    void recordsInitialStockAndRecalculatesLevel() {
        TankStockOperationDTO dto = operation(StockMovementType.INITIAL_STOCK, 600);
        mockLocked(tank);
        when(movementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(movementMapper.toResponseDTO(any())).thenReturn(new StockMovementResponseDTO());

        service.recordStockOperation(3L, dto);

        assertEquals(600, tank.getCurrentStock());
        assertEquals(TankStockLevel.NORMAL, tank.getStockLevel());
        verify(movementRepository).save(argThat(m -> m.getQuantity() == 600
                && m.getStockBefore() == 0 && m.getStockAfter() == 600));
    }

    @Test
    void rejectsSecondInitialStock() {
        tank.setCurrentStock(100);
        mockLockedWithoutUser(tank);
        assertThrows(BusinessRuleException.class,
                () -> service.recordStockOperation(3L, operation(StockMovementType.INITIAL_STOCK, 50)));
        verify(movementRepository, never()).save(any());
    }

    @Test
    void rejectsMovementAboveUsableCapacity() {
        tank.setCurrentStock(900);
        mockLocked(tank);
        assertThrows(BusinessRuleException.class,
                () -> service.recordStockOperation(3L, operation(StockMovementType.RECOVERY, 101)));
        assertEquals(900, tank.getCurrentStock());
    }

    @Test
    void rejectsOutputGreaterThanAvailableStock() {
        tank.setCurrentStock(50);
        mockLocked(tank);
        assertThrows(InsufficientStockException.class,
                () -> service.recordStockOperation(3L, operation(StockMovementType.SPILL_OR_LOSS, 60)));
        verify(movementRepository, never()).save(any());
    }

    @Test
    void recalculatesEveryStockLevel() {
        assertLevelAfterInitial(700, TankStockLevel.NORMAL);
        resetForMovement(); assertLevelAfterInitial(500, TankStockLevel.LOW);
        resetForMovement(); assertLevelAfterInitial(250, TankStockLevel.CRITICAL);
        resetForMovement(); assertLevelAfterInitial(100, TankStockLevel.UNAVAILABLE);
    }

    @Test
    void transfersFuelAtomicallyWithCommonReference() {
        tank.setCurrentStock(700);
        Tank destination = tank(4L, station, grade, 100);
        when(tankRepository.findWithLockById(3L)).thenReturn(Optional.of(tank));
        when(tankRepository.findWithLockById(4L)).thenReturn(Optional.of(destination));
        mockCurrentUser();
        when(movementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(movementMapper.toResponseDTO(any())).thenReturn(new StockMovementResponseDTO());

        service.transfer(transfer(3L, 4L, 200));

        assertEquals(500, tank.getCurrentStock());
        assertEquals(300, destination.getCurrentStock());
        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(movementRepository, times(2)).save(captor.capture());
        List<StockMovement> movements = captor.getAllValues();
        assertEquals(StockMovementType.TRANSFER_OUT, movements.get(0).getMovementType());
        assertEquals(StockMovementType.TRANSFER_IN, movements.get(1).getMovementType());
        assertEquals(movements.get(0).getReference(), movements.get(1).getReference());
    }

    @Test
    void rejectsTransferBetweenDifferentGrades() {
        Grade otherGrade = new Grade(); otherGrade.setId(8L); otherGrade.setStation(station);
        Tank destination = tank(4L, station, otherGrade, 0);
        when(tankRepository.findWithLockById(3L)).thenReturn(Optional.of(tank));
        when(tankRepository.findWithLockById(4L)).thenReturn(Optional.of(destination));
        assertThrows(BusinessRuleException.class, () -> service.transfer(transfer(3L, 4L, 10)));
        verify(movementRepository, never()).save(any());
    }

    @Test
    void rejectsTransferWhenDestinationWouldOverflow() {
        tank.setCurrentStock(500);
        Tank destination = tank(4L, station, grade, 950);
        when(tankRepository.findWithLockById(3L)).thenReturn(Optional.of(tank));
        when(tankRepository.findWithLockById(4L)).thenReturn(Optional.of(destination));
        assertThrows(BusinessRuleException.class, () -> service.transfer(transfer(3L, 4L, 100)));
        assertEquals(500, tank.getCurrentStock());
        assertEquals(950, destination.getCurrentStock());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void deletesOnlyUnusedEmptyTank() {
        when(tankRepository.findById(3L)).thenReturn(Optional.of(tank));
        service.delete(3L);
        verify(tankRepository).delete(tank);
    }

    @Test
    void refusesDeletionWhenTankHasMovementHistory() {
        when(tankRepository.findById(3L)).thenReturn(Optional.of(tank));
        when(movementRepository.existsByTankId(3L)).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> service.delete(3L));
        verify(tankRepository, never()).delete(any());
    }

    @Test
    void rejectsUnsupportedManualMovementType() {
        assertThrows(BusinessRuleException.class,
                () -> service.recordStockOperation(3L, operation(StockMovementType.FUEL_SALE, 10)));
    }

    @Test
    void requiresAdminForInitialStockAndAdjustments() {
        mockLocked(tank);
        when(movementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(movementMapper.toResponseDTO(any())).thenReturn(new StockMovementResponseDTO());
        service.recordStockOperation(3L, operation(StockMovementType.POSITIVE_ADJUSTMENT, 10));
        verify(currentUserService).requireAnyRole("ADMIN");
    }

    @Test
    void allowsAdminOrOperatorForLossOperations() {
        tank.setCurrentStock(100);
        mockLocked(tank);
        when(movementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(movementMapper.toResponseDTO(any())).thenReturn(new StockMovementResponseDTO());
        service.recordStockOperation(3L, operation(StockMovementType.SPILL_OR_LOSS, 10));
        verify(currentUserService).requireAnyRole("ADMIN", "OPERATOR");
    }

    @Test
    void repeatedOperationKeyReturnsExistingMovementWithoutChangingStock() {
        tank.setCurrentStock(400);
        StockMovement existing = new StockMovement(); existing.setTank(tank);
        existing.setMovementType(StockMovementType.NEGATIVE_ADJUSTMENT);
        existing.setOperationKey("operation-key-00000001");
        when(tankRepository.findWithLockById(3L)).thenReturn(Optional.of(tank));
        when(movementRepository.findAllByOperationKeyOrderByIdAsc("operation-key-00000001"))
                .thenReturn(List.of(existing));
        when(movementMapper.toResponseDTO(existing)).thenReturn(new StockMovementResponseDTO());

        service.recordStockOperation(3L, operation(StockMovementType.NEGATIVE_ADJUSTMENT, 20));

        assertEquals(400, tank.getCurrentStock());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void repeatedTransferReturnsBothExistingMovements() {
        tank.setCurrentStock(700);
        Tank destination = tank(4L, station, grade, 100);
        StockMovement out = movement(tank, StockMovementType.TRANSFER_OUT);
        StockMovement in = movement(destination, StockMovementType.TRANSFER_IN);
        when(tankRepository.findWithLockById(3L)).thenReturn(Optional.of(tank));
        when(tankRepository.findWithLockById(4L)).thenReturn(Optional.of(destination));
        when(movementRepository.findAllByOperationKeyOrderByIdAsc("operation-key-00000001"))
                .thenReturn(List.of(out, in));
        when(movementMapper.toResponseDTO(any())).thenReturn(new StockMovementResponseDTO());

        assertEquals(2, service.transfer(transfer(3L, 4L, 200)).size());
        assertEquals(700, tank.getCurrentStock());
        assertEquals(100, destination.getCurrentStock());
        verify(movementRepository, never()).save(any());
    }

    private Tank tank(Long id, Station tankStation, Grade tankGrade, double stock) {
        Tank result = new Tank(); result.setId(id); result.setStation(tankStation); result.setGrade(tankGrade);
        result.setCapacity(1100); result.setUsableCapacity(1000); result.setMinimumOperationalStock(100);
        result.setCriticalLevel(250); result.setMinimumAlertLevel(500);
        result.setOperationalStatus(TankOperationalStatus.ACTIVE); result.setCurrentStock(stock);
        return result;
    }

    private TankCreateDTO validCreateDTO() {
        TankCreateDTO dto = new TankCreateDTO(); dto.setCode(" TK-01 "); dto.setName("Tank 1");
        dto.setCapacity(1100.0); dto.setUsableCapacity(1000.0); dto.setMinimumOperationalStock(100.0);
        dto.setCriticalLevel(250.0); dto.setMinimumAlertLevel(500.0); dto.setAllowedDifferenceThreshold(20.0);
        dto.setStationId(1L); dto.setGradeId(2L); return dto;
    }

    private TankStockOperationDTO operation(StockMovementType type, double quantity) {
        TankStockOperationDTO dto = new TankStockOperationDTO(); dto.setMovementType(type);
        dto.setOperationKey("operation-key-00000001");
        dto.setQuantity(quantity); dto.setReason("Verified reason"); return dto;
    }

    private TankTransferDTO transfer(Long source, Long destination, double quantity) {
        TankTransferDTO dto = new TankTransferDTO(); dto.setSourceTankId(source); dto.setDestinationTankId(destination);
        dto.setOperationKey("operation-key-00000001");
        dto.setQuantity(quantity); dto.setReason("Operational transfer"); return dto;
    }

    private StockMovement movement(Tank movementTank, StockMovementType type) {
        StockMovement movement = new StockMovement(); movement.setTank(movementTank);
        movement.setMovementType(type); movement.setOperationKey("operation-key-00000001"); return movement;
    }

    private void mockLocked(Tank value) { mockLockedWithoutUser(value); mockCurrentUser(); }
    private void mockLockedWithoutUser(Tank value) { when(tankRepository.findWithLockById(value.getId())).thenReturn(Optional.of(value)); }
    private void mockCurrentUser() {
        when(currentUserService.userId()).thenReturn(9L);
        when(appUserRepository.findById(9L)).thenReturn(Optional.of(user));
    }
    private void assertLevelAfterInitial(double quantity, TankStockLevel expected) {
        mockLocked(tank); when(movementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(movementMapper.toResponseDTO(any())).thenReturn(new StockMovementResponseDTO());
        service.recordStockOperation(3L, operation(StockMovementType.INITIAL_STOCK, quantity));
        assertEquals(expected, tank.getStockLevel());
    }
    private void resetForMovement() {
        reset(tankRepository, movementRepository, appUserRepository, movementMapper, currentUserService);
        tank.setCurrentStock(0); tank.setStockLevel(TankStockLevel.EMPTY);
    }
}
