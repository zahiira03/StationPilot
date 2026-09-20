package com.aza.stationmanagement.service.impl;

import com.aza.stationmanagement.dto.dashboard.FuelKpiResponse;
import com.aza.stationmanagement.entities.enums.TransactionStatus;
import com.aza.stationmanagement.entities.enums.PaymentStatus;
import com.aza.stationmanagement.entities.enums.SaleType;
import com.aza.stationmanagement.repository.SalePaymentRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.repository.TransactionRepository;
import com.aza.stationmanagement.repository.projection.FuelDistributionProjection;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.interfaces.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final StationRepository stationRepository;
    private final TransactionRepository transactionRepository;
    private final SalePaymentRepository salePaymentRepository;
    private final CurrentUserService currentUserService;

    @Override
    public FuelKpiResponse getFuelKpis(
            Long stationId,
            LocalDate from,
            LocalDate to
    ) {

        // 1. Valider la période
        if (from == null || to == null || !from.isBefore(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid date range"
            );
        }



        // 2. Récupérer les stations créées par l'utilisateur
        List<Long> stationIds = stationRepository
                .findAllByCreatedByIdOrderByNameAsc(
                        currentUserService.userId()
                )
                .stream()
                .map(station -> station.getId())
                .toList();

        // 3. Vérifier l'accès à la station demandée
        if (!stationIds.contains(stationId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied to this station"
            );
        }

        // 4. Calculer les KPI
        FuelDistributionProjection distributionKpis =
                transactionRepository.getFuelDistributionKpis(
                        stationId,
                        TransactionStatus.DISPENSED,
                        from.atStartOfDay(),
                        to.atStartOfDay()
                );

        BigDecimal collectedAmount = salePaymentRepository.sumCollectedAmountByStationAndPeriod(
                stationId,
                SaleType.FUEL,
                PaymentStatus.COMPLETED,
                from.atStartOfDay(),
                to.atStartOfDay()
        );

        var hourlySales = salePaymentRepository.getHourlyCompletedSales(
                stationId, PaymentStatus.COMPLETED, SaleType.FUEL, SaleType.SHOP,
                from.atStartOfDay(), to.atStartOfDay()).stream()
                .map(point -> new FuelKpiResponse.HourlySalePoint(
                        point.getHour(), point.getFuelAmount(), point.getShopAmount()))
                .toList();

        var salesBreakdown = new java.util.ArrayList<>(salePaymentRepository.getFuelSalesBreakdown(
                stationId, PaymentStatus.COMPLETED, SaleType.FUEL,
                from.atStartOfDay(), to.atStartOfDay()).stream()
                .map(item -> new FuelKpiResponse.SalesBreakdownItem(item.getLabel(), item.getAmount()))
                .toList());
        BigDecimal shopAmount = hourlySales.stream()
                .map(FuelKpiResponse.HourlySalePoint::shopAmountMad)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (shopAmount.signum() > 0) {
            salesBreakdown.add(new FuelKpiResponse.SalesBreakdownItem("Boutique", shopAmount));
        }

        // 5. Construire la réponse
        return new FuelKpiResponse(
                collectedAmount,
                BigDecimal.valueOf(distributionKpis.getTotalVolume()),
                distributionKpis.getTransactionCount(),
                hourlySales,
                salesBreakdown
        );
    }
}
