package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.tankmeasure.TankMeasureCreateDTO;
import com.aza.stationmanagement.dto.tankmeasure.TankMeasureResponseDTO;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.mapper.TankMeasureMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.AlertLifecycleService;
import com.aza.stationmanagement.service.impl.TankMeasureServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TankMeasureServiceImplTest {
    @Mock TankRepository tankRepository;
    @Mock TankMeasureRepository measureRepository;
    @Mock AppUserRepository appUserRepository;
    @Mock TankMeasureMapper mapper;
    @Mock CurrentUserService currentUserService;
    @Mock AlertLifecycleService alertLifecycleService;
    @Mock AlertRepository alertRepository;
    @InjectMocks TankMeasureServiceImpl service;

    private Tank tank;
    private AppUser user;

    @BeforeEach
    void setUp() {
        Station station = new Station(); station.setId(1L);
        tank = new Tank(); tank.setId(2L); tank.setCode("TK-01"); tank.setStation(station);
        tank.setCapacity(1200); tank.setCurrentStock(800); tank.setAllowedDifferenceThreshold(20);
        user = new AppUser(); user.setId(3L);
    }

    @Test
    void createsImmutableSnapshotAndDetectsDiscrepancy() {
        TankMeasureCreateDTO dto = measure(760);
        when(tankRepository.findWithLockById(2L)).thenReturn(Optional.of(tank));
        when(currentUserService.userId()).thenReturn(3L);
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(user));
        when(measureRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponseDTO(any())).thenReturn(new TankMeasureResponseDTO());

        service.create(2L, dto);

        ArgumentCaptor<TankMeasure> captor = ArgumentCaptor.forClass(TankMeasure.class);
        verify(measureRepository).save(captor.capture());
        assertEquals(760, captor.getValue().getMeasuredStock());
        assertEquals(800, captor.getValue().getTheoreticalStock());
        assertEquals(-40, captor.getValue().getDifference());
        assertNotNull(captor.getValue().getMeasuredAt());
        assertSame(user, captor.getValue().getPerformedBy());
        assertEquals(800, tank.getCurrentStock());
        verify(alertLifecycleService).detectDiscrepancy(captor.getValue());
    }

    @Test
    void rejectsMeasureAbovePhysicalCapacity() {
        when(tankRepository.findWithLockById(2L)).thenReturn(Optional.of(tank));
        assertThrows(BusinessRuleException.class, () -> service.create(2L, measure(1201)));
        verify(measureRepository, never()).save(any());
    }

    @Test
    void latestMeasureRequiresExistingHistory() {
        when(tankRepository.findById(2L)).thenReturn(Optional.of(tank));
        assertThrows(ResourceNotFoundException.class, () -> service.findLatest(2L));
    }

    @Test
    void adminInvalidatesMeasureWithoutDeletingItAndResolvesItsAlert() {
        TankMeasure measure = new TankMeasure(); measure.setId(5L); measure.setTank(tank);
        measure.setMeasureStatus(TankMeasureStatus.VALID);
        Alert alert = new Alert(); alert.setAlertStatus(AlertStatus.OPEN);
        when(tankRepository.findById(2L)).thenReturn(Optional.of(tank));
        when(measureRepository.findById(5L)).thenReturn(Optional.of(measure));
        when(currentUserService.userId()).thenReturn(3L);
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(user));
        when(measureRepository.save(measure)).thenReturn(measure);
        when(alertRepository.findAllBySourceMeasureIdAndAlertStatusIn(eq(5L), any()))
                .thenReturn(java.util.List.of(alert));
        when(mapper.toResponseDTO(measure)).thenReturn(new TankMeasureResponseDTO());

        service.invalidate(2L, 5L, " Erreur de saisie ");

        assertEquals(TankMeasureStatus.INVALIDATED, measure.getMeasureStatus());
        assertEquals("Erreur de saisie", measure.getInvalidationReason());
        assertEquals(AlertStatus.RESOLVED, alert.getAlertStatus());
        verify(currentUserService).requireAnyRole("ADMIN");
        verify(measureRepository, never()).delete(any());
    }

    @Test
    void creationRequiresOperationalRoleAndStationAccess() {
        when(tankRepository.findWithLockById(2L)).thenReturn(Optional.of(tank));
        when(currentUserService.userId()).thenReturn(3L);
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(user));
        when(measureRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponseDTO(any())).thenReturn(new TankMeasureResponseDTO());
        service.create(2L, measure(800));
        verify(currentUserService).requireAnyRole("ADMIN", "OPERATOR");
        verify(currentUserService).requireSameStation(1L);
    }

    private TankMeasureCreateDTO measure(double stock) {
        TankMeasureCreateDTO dto = new TankMeasureCreateDTO();
        dto.setMeasuredStock(stock); dto.setTemperature(21.5); dto.setWaterLevel(0.5);
        dto.setRemark(" Mesure manuelle ");
        return dto;
    }
}
