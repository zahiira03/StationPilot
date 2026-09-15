package com.aza.stationmanagement;

import com.aza.stationmanagement.entities.Alert;
import com.aza.stationmanagement.entities.Tank;
import com.aza.stationmanagement.entities.TankMeasure;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.repository.AlertRepository;
import com.aza.stationmanagement.service.impl.AlertLifecycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertLifecycleServiceTest {
    @Mock AlertRepository repository;
    @InjectMocks AlertLifecycleService service;
    private Tank tank;

    @BeforeEach
    void setUp() {
        tank = new Tank(); tank.setId(1L); tank.setCode("TK-01");
        tank.setCurrentStock(200); tank.setMinimumOperationalStock(100);
        tank.setCriticalLevel(250); tank.setMinimumAlertLevel(500);
        tank.setAllowedDifferenceThreshold(20);
        lenient().when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsOnlyCurrentCriticalLevelAlert() {
        tank.setStockLevel(TankStockLevel.CRITICAL);
        service.synchronizeStockLevel(tank);
        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(repository).save(captor.capture());
        assertEquals(AlertType.CRITICAL_STOCK, captor.getValue().getAlertType());
        assertEquals(AlertSeverity.HIGH, captor.getValue().getAlertSeverity());
        assertEquals(AlertStatus.OPEN, captor.getValue().getAlertStatus());
    }

    @Test
    void updatesExistingAlertWithoutDuplicatingIt() {
        tank.setStockLevel(TankStockLevel.LOW);
        Alert existing = new Alert(); existing.setAlertType(AlertType.LOW_STOCK);
        existing.setAlertStatus(AlertStatus.ACKNOWLEDGED);
        when(repository.findFirstByTankIdAndAlertTypeAndAlertStatusIn(eq(1L), eq(AlertType.LOW_STOCK), any()))
                .thenReturn(Optional.of(existing));
        service.synchronizeStockLevel(tank);
        verify(repository).save(existing);
        assertEquals(AlertStatus.ACKNOWLEDGED, existing.getAlertStatus());
    }

    @Test
    void normalStockAutomaticallyResolvesActiveLevelAlert() {
        tank.setStockLevel(TankStockLevel.NORMAL);
        Alert existing = new Alert(); existing.setAlertType(AlertType.LOW_STOCK);
        existing.setAlertStatus(AlertStatus.OPEN);
        when(repository.findAllByTankIdAndAlertTypeInAndAlertStatusIn(eq(1L), any(), any()))
                .thenReturn(List.of(existing));
        service.synchronizeStockLevel(tank);
        assertEquals(AlertStatus.RESOLVED, existing.getAlertStatus());
        assertNotNull(existing.getResolvedAt());
        verify(repository).save(existing);
    }

    @Test
    void discrepancyAtThresholdDoesNotCreateAlert() {
        assertNull(service.detectDiscrepancy(measure(780, 800)));
        verify(repository, never()).save(any());
    }

    @Test
    void largeDiscrepancyCreatesHighSeverityAlert() {
        Alert alert = service.detectDiscrepancy(measure(750, 800));
        assertNotNull(alert);
        assertEquals(AlertType.STOCK_DISCREPANCY, alert.getAlertType());
        assertEquals(AlertSeverity.HIGH, alert.getAlertSeverity());
        assertEquals(-50, alert.getObservedValue() - alert.getExpectedValue());
        assertNotNull(alert.getSourceMeasure());
    }

    private TankMeasure measure(double measured, double theoretical) {
        TankMeasure measure = new TankMeasure(); measure.setTank(tank);
        measure.setMeasuredStock(measured); measure.setTheoreticalStock(theoretical);
        return measure;
    }
}
