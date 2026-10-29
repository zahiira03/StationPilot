package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.ShopCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShopCategoryRepository extends JpaRepository<ShopCategory, Long> {
    List<ShopCategory> findAllByStationIdOrderByNameAsc(Long stationId);
    boolean existsByStationIdAndCode(Long stationId, String code);
    boolean existsByStationIdAndNormalizedNameAndIdNot(Long stationId, String name, Long id);
}
