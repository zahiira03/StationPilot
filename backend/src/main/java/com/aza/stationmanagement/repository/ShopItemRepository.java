package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.ShopItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShopItemRepository extends JpaRepository<ShopItem, Long> {

    Optional<ShopItem> findByIdAndStationId(Long shopItemId, Long stationId);

    Page<ShopItem> findAllByStationIdOrderByNameAsc(Long stationId, Pageable pageable);

    boolean existsByStationIdAndCodeIgnoreCase(Long stationId, String code);

    boolean existsByStationIdAndCodeIgnoreCaseAndIdNot(Long stationId, String code, Long shopItemId);

    @Query("""
            select item
            from ShopItem item
            where item.station.id = :stationId
              and item.active = true
              and item.stock <= item.minimumStock
            order by item.stock asc, item.name asc
            """)
    Page<ShopItem> findLowStockItems(@Param("stationId") Long stationId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select item
            from ShopItem item
            where item.id = :shopItemId
              and item.station.id = :stationId
            """)
    Optional<ShopItem> findByIdAndStationIdForUpdate(
            @Param("shopItemId") Long shopItemId,
            @Param("stationId") Long stationId
    );
}
