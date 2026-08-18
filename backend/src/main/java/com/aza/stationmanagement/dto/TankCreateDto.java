package com.aza.stationmanagement.dto;

public record  TankCreateDto(
        String name,
        double capacity,
        double minimumAlertLevel,
        double criticalLevel,
        double allowedDifferenceThreshold,
        String location,
        Long gradeID
){}

