package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.repository.SaleLineRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/stations/{stationId}/dashboard/top-products")
@RequiredArgsConstructor
public class DashboardProductsController {
    private final SaleLineRepository saleLineRepository;
    private final StationRepository stationRepository;
    private final CurrentUserService currentUserService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<SaleLineRepository.TopProduct> getTopProducts(
            @PathVariable Long stationId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (!from.isBefore(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date range");
        }
        boolean allowed = stationRepository.findAllByCreatedByIdOrderByNameAsc(currentUserService.userId())
                .stream().anyMatch(station -> station.getId().equals(stationId));
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this station");
        }
        return saleLineRepository.findTopProducts(stationId, from.atStartOfDay(), to.atStartOfDay(), PageRequest.of(0, 5));
    }
}
