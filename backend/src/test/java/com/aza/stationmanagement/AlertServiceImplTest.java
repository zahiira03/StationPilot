package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.alert.AlertResponseDTO;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.mapper.AlertMapper;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.AlertServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceImplTest {
    @Mock AlertRepository alertRepository;
    @Mock TankRepository tankRepository;
    @Mock StationRepository stationRepository;
    @Mock AppUserRepository appUserRepository;
    @Mock AlertMapper mapper;
    @Mock CurrentUserService currentUserService;
    @InjectMocks AlertServiceImpl service;

    private Alert alert;
    private AppUser user;

    @BeforeEach
    void setUp() {
        Station station = new Station(); station.setId(1L);
        Tank tank = new Tank(); tank.setId(2L); tank.setStation(station);
        alert = new Alert(); alert.setId(4L); alert.setTank(tank); alert.setAlertStatus(AlertStatus.OPEN);
        alert.setAlertType(AlertType.STOCK_DISCREPANCY); alert.setAlertSeverity(AlertSeverity.MEDIUM);
        user = new AppUser(); user.setId(3L);
    }

    @Test
    void acknowledgesOpenAlertWithCurrentUser() {
        mockAlertAndUser();
        when(alertRepository.save(alert)).thenReturn(alert);
        when(mapper.toResponseDTO(alert)).thenReturn(new AlertResponseDTO());
        service.acknowledge(4L);
        assertEquals(AlertStatus.ACKNOWLEDGED, alert.getAlertStatus());
        assertSame(user, alert.getAcknowledgedBy());
        assertNotNull(alert.getAcknowledgedAt());
    }

    @Test
    void repeatedAcknowledgementIsIdempotent() {
        alert.setAlertStatus(AlertStatus.ACKNOWLEDGED);
        when(alertRepository.findById(4L)).thenReturn(Optional.of(alert));
        when(mapper.toResponseDTO(alert)).thenReturn(new AlertResponseDTO());
        service.acknowledge(4L);
        verify(alertRepository, never()).save(any());
    }

    @Test
    void resolutionRequiresActiveAlertAndStoresComment() {
        mockAlertAndUser();
        when(alertRepository.save(alert)).thenReturn(alert);
        when(mapper.toResponseDTO(alert)).thenReturn(new AlertResponseDTO());
        service.resolve(4L, " Écart contrôlé ");
        assertEquals(AlertStatus.RESOLVED, alert.getAlertStatus());
        assertEquals("Écart contrôlé", alert.getResolutionComment());
        assertSame(user, alert.getResolvedBy());
    }

    @Test
    void rejectsResolutionOfResolvedAlert() {
        alert.setAlertStatus(AlertStatus.RESOLVED);
        when(alertRepository.findById(4L)).thenReturn(Optional.of(alert));
        assertThrows(BusinessRuleException.class, () -> service.resolve(4L, "Already done"));
    }

    @Test
    void refusesManualResolutionOfLevelAlert() {
        alert.setAlertType(AlertType.CRITICAL_STOCK);
        when(alertRepository.findById(4L)).thenReturn(Optional.of(alert));
        assertThrows(BusinessRuleException.class, () -> service.resolve(4L, "Stock checked"));
    }

    @Test
    void highDiscrepancyRequiresAdministrator() {
        alert.setAlertSeverity(AlertSeverity.HIGH);
        when(alertRepository.findById(4L)).thenReturn(Optional.of(alert));
        when(currentUserService.isAdmin()).thenReturn(false);
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.resolve(4L, "Investigation completed"));
    }

    @Test
    void operatorCanAddInvestigationNote() {
        mockAlertAndUser();
        when(alertRepository.save(alert)).thenReturn(alert);
        when(mapper.toResponseDTO(alert)).thenReturn(new AlertResponseDTO());
        service.addInvestigation(4L, " Contrôle de jauge en cours ");
        assertEquals("Contrôle de jauge en cours", alert.getInvestigationNote());
        assertSame(user, alert.getInvestigatedBy());
        assertNotNull(alert.getInvestigatedAt());
    }

    private void mockAlertAndUser() {
        when(alertRepository.findById(4L)).thenReturn(Optional.of(alert));
        when(currentUserService.userId()).thenReturn(3L);
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(user));
    }
}
