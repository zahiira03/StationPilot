package com.aza.stationmanagement;

import com.aza.stationmanagement.dto.dashboard.FuelKpiResponse;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import com.aza.stationmanagement.entities.enums.SaleType;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.repository.SalePaymentRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
import com.aza.stationmanagement.repository.projection.FuelDistributionProjection;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.impl.DashboardServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {
    @Mock StationRepository stationRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock SalePaymentRepository salePaymentRepository;
    @Mock CurrentUserService currentUserService;
    @InjectMocks DashboardServiceImpl dashboardService;

    private final LocalDate from = LocalDate.of(2026, 9, 1);
    private final LocalDate to = LocalDate.of(2026, 9, 20);

    @Test
    void combinesDistributedFuelWithConfirmedFuelCollections() {
        authorizeStation(2L);
        FuelDistributionProjection distribution = distribution(90.0, 3L);
        when(transactionRepository.getFuelDistributionKpis(2L, TransactionStatus.DISPENSED,
                from.atStartOfDay(), to.atStartOfDay())).thenReturn(distribution);
        when(salePaymentRepository.sumCollectedAmountByStationAndPeriod(2L, SaleType.FUEL,
                PaymentStatus.COMPLETED, from.atStartOfDay(), to.atStartOfDay()))
                .thenReturn(new BigDecimal("800.00"));

        FuelKpiResponse result = dashboardService.getFuelKpis(2L, from, to);

        assertThat(result.fuelCollectedAmountMad()).isEqualByComparingTo("800.00");
        assertThat(result.volumeLiters()).isEqualByComparingTo("90.0");
        assertThat(result.transactionCount()).isEqualTo(3L);
    }

    @Test
    void completedDistributionWithoutPaymentDoesNotIncreaseCollectedAmount() {
        authorizeStation(2L);
        FuelDistributionProjection distribution = distribution(25.0, 1L);
        when(transactionRepository.getFuelDistributionKpis(2L, TransactionStatus.DISPENSED,
                from.atStartOfDay(), to.atStartOfDay())).thenReturn(distribution);
        when(salePaymentRepository.sumCollectedAmountByStationAndPeriod(2L, SaleType.FUEL,
                PaymentStatus.COMPLETED, from.atStartOfDay(), to.atStartOfDay())).thenReturn(BigDecimal.ZERO);

        FuelKpiResponse result = dashboardService.getFuelKpis(2L, from, to);

        assertThat(result.fuelCollectedAmountMad()).isZero();
        assertThat(result.volumeLiters()).isEqualByComparingTo("25.0");
        assertThat(result.transactionCount()).isOne();
    }

    @Test
    void authorizedStationWithoutActivityReturnsZeros() {
        authorizeStation(2L);
        FuelDistributionProjection distribution = distribution(0.0, 0L);
        when(transactionRepository.getFuelDistributionKpis(anyLong(), any(), any(), any()))
                .thenReturn(distribution);
        when(salePaymentRepository.sumCollectedAmountByStationAndPeriod(anyLong(), any(), any(), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        FuelKpiResponse result = dashboardService.getFuelKpis(2L, from, to);

        assertThat(result.fuelCollectedAmountMad()).isZero();
        assertThat(result.volumeLiters()).isZero();
        assertThat(result.transactionCount()).isZero();
    }

    @Test
    void deniesStationNotCreatedByCurrentAdministrator() {
        when(currentUserService.userId()).thenReturn(1L);
        when(stationRepository.findAllByCreatedByIdOrderByNameAsc(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> dashboardService.getFuelKpis(2L, from, to))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(transactionRepository, salePaymentRepository);
    }

    @Test
    void rejectsInvalidDateRange() {
        assertThatThrownBy(() -> dashboardService.getFuelKpis(2L, to, from))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(stationRepository, transactionRepository, salePaymentRepository);
    }

    private void authorizeStation(Long stationId) {
        Station station = new Station();
        station.setId(stationId);
        when(currentUserService.userId()).thenReturn(1L);
        when(stationRepository.findAllByCreatedByIdOrderByNameAsc(1L)).thenReturn(List.of(station));
    }

    private FuelDistributionProjection distribution(double volume, long count) {
        FuelDistributionProjection projection = mock(FuelDistributionProjection.class);
        when(projection.getTotalVolume()).thenReturn(volume);
        when(projection.getTransactionCount()).thenReturn(count);
        return projection;
    }
}
