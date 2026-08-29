package com.aza.stationmanagement.dto;

public record TankResponseDto(
        Long id,
        String code,
        String name,
        double capacity,
        String location,
        String gradeName
) {}
