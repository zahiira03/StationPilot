package com.aza.stationmanagement.controller;

import com.aza.stationmanagement.service.ShopCategoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/shop-categories")
@RequiredArgsConstructor
public class ShopCategoryController {
    private final ShopCategoryService service;
    public record NameRequest(@NotBlank @Size(max = 100) String name) {}

    @GetMapping("/station/{stationId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CASHIER')")
    public List<ShopCategoryService.CategoryResponse> list(@PathVariable Long stationId) {
        return service.list(stationId);
    }

    @PostMapping("/station/{stationId}")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ShopCategoryService.CategoryResponse create(@PathVariable Long stationId, @Valid @RequestBody NameRequest request) {
        try { return service.create(stationId, request.name()); }
        catch (DataIntegrityViolationException exception) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette catégorie existe déjà."); }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ShopCategoryService.CategoryResponse rename(@PathVariable Long id, @Valid @RequestBody NameRequest request) {
        try { return service.rename(id, request.name()); }
        catch (DataIntegrityViolationException exception) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette catégorie existe déjà."); }
    }
}
