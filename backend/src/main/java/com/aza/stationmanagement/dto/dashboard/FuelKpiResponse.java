package com.aza.stationmanagement.dto.dashboard;


import java.math.BigDecimal;
import java.util.List;

public record FuelKpiResponse(
        BigDecimal fuelCollectedAmountMad,
        BigDecimal volumeLiters,
        long transactionCount,
        List<HourlySalePoint> hourlySales,
        List<SalesBreakdownItem> salesBreakdown
) {
    public record HourlySalePoint(int hour, BigDecimal fuelAmountMad, BigDecimal shopAmountMad) {}
    public record SalesBreakdownItem(String label, BigDecimal amountMad) {}
}
