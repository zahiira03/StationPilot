package com.aza.stationmanagement.notification;
public record AlertRaised(Long id,Long stationId,String type,String severity,String title,String message) {}
