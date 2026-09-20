package com.aza.stationmanagement.service.interfaces;

import com.aza.stationmanagement.dto.dashboard.FuelKpiResponse;
import java.time.LocalDate;

public interface DashboardService {

    FuelKpiResponse getFuelKpis(
            Long stationId,
            LocalDate from,
            LocalDate to
    );
}