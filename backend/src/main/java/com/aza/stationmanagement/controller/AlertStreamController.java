package com.aza.stationmanagement.controller;
import com.aza.stationmanagement.notification.AlertStreamService;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
@RestController @RequestMapping("/api/alerts") @RequiredArgsConstructor
public class AlertStreamController {
 private final AlertStreamService stream;
 private final CurrentUserService current;
 @GetMapping(value="/stations/{stationId}/stream",produces="text/event-stream") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
 public SseEmitter subscribe(@PathVariable Long stationId){current.requireSameStation(stationId);return stream.subscribe(current.userId(),stationId);}
}
