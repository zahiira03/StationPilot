package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.station.StationCreateDTO;
import com.aza.stationmanagement.dto.station.StationResponseDTO;
import com.aza.stationmanagement.entities.AppUser;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.mapper.StationMapper;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.repository.PumpRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TankRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.StationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationServiceImplTest {
    @Mock StationRepository stationRepository;
    @Mock TankRepository tankRepository;
    @Mock PumpRepository pumpRepository;
    @Mock AppUserRepository appUserRepository;
    @Mock StationMapper stationMapper;
    @Mock CurrentUserService currentUserService;
    @InjectMocks StationServiceImpl service;

    @Test
    void assignsAuthenticatedAdminAsCreator() {
        StationCreateDTO request = new StationCreateDTO();
        request.setCode(" st-02 ");
        request.setName(" Station Two ");
        AppUser admin = new AppUser();
        admin.setId(9L);
        Station mapped = new Station();
        Station saved = new Station();
        saved.setId(2L);

        when(currentUserService.userId()).thenReturn(9L);
        when(appUserRepository.findById(9L)).thenReturn(Optional.of(admin));
        when(stationMapper.toEntity(request)).thenReturn(mapped);
        when(stationRepository.save(mapped)).thenReturn(saved);
        when(stationMapper.toResponseDTO(saved)).thenReturn(new StationResponseDTO());

        service.create(request);

        assertThat(mapped.getCreatedBy()).isSameAs(admin);
        verify(stationRepository).save(mapped);
    }

    @Test
    void listsOnlyStationsCreatedByAuthenticatedAdmin() {
        Station station = new Station();
        when(currentUserService.userId()).thenReturn(9L);
        when(stationRepository.findAllByCreatedByIdOrderByNameAsc(9L)).thenReturn(List.of(station));
        when(stationMapper.toResponseDTO(station)).thenReturn(new StationResponseDTO());

        assertThat(service.findAll()).hasSize(1);
        verify(stationRepository).findAllByCreatedByIdOrderByNameAsc(9L);
    }

    @Test
    void adminCannotReadStationCreatedByAnotherAdmin() {
        AppUser creator = new AppUser();
        creator.setId(10L);
        Station station = new Station();
        station.setId(2L);
        station.setCreatedBy(creator);

        when(stationRepository.findById(2L)).thenReturn(Optional.of(station));
        when(currentUserService.isAdmin()).thenReturn(true);
        when(currentUserService.userId()).thenReturn(9L);

        assertThatThrownBy(() -> service.findById(2L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You can only manage stations that you created");
    }
}
