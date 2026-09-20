package com.aza.stationmanagement.service;

import com.aza.stationmanagement.entities.ShopCategory;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.exception.ResourceNotFoundException;
import com.aza.stationmanagement.repository.ShopCategoryRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShopCategoryService {
    private final ShopCategoryRepository categories;
    private final StationRepository stations;
    private final CurrentUserService currentUser;

    public record CategoryResponse(Long id, String code, String name, Long stationId) {}

    public List<CategoryResponse> list(Long stationId) {
        currentUser.requireSameStation(stationId);
        return categories.findAllByStationIdOrderByNameAsc(stationId).stream().map(this::response).toList();
    }

    @Transactional
    public CategoryResponse create(Long stationId, String name) {
        currentUser.requireAnyRole("ADMIN");
        currentUser.requireSameStation(stationId);
        ShopCategory category = new ShopCategory();
        category.setStation(stations.findById(stationId).orElseThrow(() -> new ResourceNotFoundException("Station introuvable.")));
        category.setCode(UUID.randomUUID().toString());
        setName(category, name);
        return response(categories.saveAndFlush(category));
    }

    @Transactional
    public CategoryResponse rename(Long id, String name) {
        currentUser.requireAnyRole("ADMIN");
        ShopCategory category = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable."));
        currentUser.requireSameStation(category.getStation().getId());
        setName(category, name);
        return response(categories.saveAndFlush(category));
    }

    public void requireCategory(Long stationId, String code) {
        if (code == null || !categories.existsByStationIdAndCode(stationId, code)) {
            throw new BusinessRuleException("Choisissez une catégorie existante de cette station.");
        }
    }

    private void setName(ShopCategory category, String value) {
        String name = value == null ? "" : value.strip();
        if (name.isBlank() || name.length() > 100) throw new BusinessRuleException("Le nom doit contenir entre 1 et 100 caractères.");
        String normalized = name.toLowerCase(Locale.ROOT);
        if (categories.existsByStationIdAndNormalizedNameAndIdNot(category.getStation().getId(), normalized,
                category.getId() == null ? -1L : category.getId())) {
            throw new ResourceAlreadyExistsException("Cette catégorie existe déjà.");
        }
        category.setName(name);
        category.setNormalizedName(normalized);
    }

    private CategoryResponse response(ShopCategory category) {
        return new CategoryResponse(category.getId(), category.getCode(), category.getName(), category.getStation().getId());
    }
}
