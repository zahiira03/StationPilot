package com.aza.stationmanagement;

import com.aza.stationmanagement.entities.ShopCategory;
import com.aza.stationmanagement.entities.Station;
import com.aza.stationmanagement.exception.BusinessRuleException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import com.aza.stationmanagement.repository.ShopCategoryRepository;
import com.aza.stationmanagement.repository.StationRepository;
import com.aza.stationmanagement.security.CurrentUserService;
import com.aza.stationmanagement.service.ShopCategoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShopCategoryServiceTest {
    @Mock ShopCategoryRepository categories;
    @Mock StationRepository stations;
    @Mock CurrentUserService currentUser;
    @InjectMocks ShopCategoryService service;

    @Test
    void adminCanCreateCustomCategoryWithNormalizedName() {
        Station station = new Station(); station.setId(1L);
        when(stations.findById(1L)).thenReturn(Optional.of(station));
        when(categories.saveAndFlush(any())).thenAnswer(call -> {
            ShopCategory category = call.getArgument(0);
            assertThat(category.getNormalizedName()).isEqualTo("produits locaux");
            category.setId(9L); return category;
        });
        var created = service.create(1L, "  Produits locaux  ");
        assertThat(created.name()).isEqualTo("Produits locaux");
        assertThat(created.code()).isNotBlank();
        assertThat(created.stationId()).isEqualTo(1L);
        verify(currentUser).requireAnyRole("ADMIN");
        verify(currentUser).requireSameStation(1L);
    }

    @Test
    void renamePreservesCategoryReferenceUsedByProducts() {
        Station station = new Station(); station.setId(1L);
        ShopCategory category = new ShopCategory();
        category.setId(9L); category.setCode("stable-code"); category.setStation(station);
        when(categories.findById(9L)).thenReturn(Optional.of(category));
        when(categories.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        assertThat(service.rename(9L, "Nouveau nom").code()).isEqualTo("stable-code");
        assertThat(category.getName()).isEqualTo("Nouveau nom");
    }

    @Test
    void duplicateNameIsRejectedWithoutSaving() {
        Station station = new Station(); station.setId(1L);
        when(stations.findById(1L)).thenReturn(Optional.of(station));
        when(categories.existsByStationIdAndNormalizedNameAndIdNot(1L, "boissons", -1L)).thenReturn(true);
        assertThatThrownBy(() -> service.create(1L, " BOISSONS ")).isInstanceOf(ResourceAlreadyExistsException.class);
        verify(categories, never()).saveAndFlush(any());
    }

    @Test
    void categoryFromAnotherStationCannotBeAssignedToProduct() {
        when(categories.existsByStationIdAndCode(1L, "foreign-category")).thenReturn(false);
        assertThatThrownBy(() -> service.requireCategory(1L, "foreign-category")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cashierCannotCreateCategories() {
        doThrow(new AccessDeniedException("Forbidden")).when(currentUser).requireAnyRole("ADMIN");
        assertThatThrownBy(() -> service.create(1L, "Privée")).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(categories, stations);
    }

    @Test
    void anotherStationCannotBeRead() {
        doThrow(new AccessDeniedException("Forbidden")).when(currentUser).requireSameStation(2L);
        assertThatThrownBy(() -> service.list(2L)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(categories);
    }
}
