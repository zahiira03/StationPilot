package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.SaleLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SaleLineRepository extends JpaRepository<SaleLine, Long> {

    interface TopProduct {
        Long getProductId();
        String getName();
        Long getQuantity();
        java.math.BigDecimal getAmountMad();
    }

    @org.springframework.data.jpa.repository.Query("""
            select line.shopItem.id as productId, max(line.itemName) as name,
                   sum(line.quantity) as quantity, sum(line.lineTotal) as amountMad
            from SaleLine line
            where line.sale.station.id = :stationId
              and line.sale.status = com.aza.stationmanagement.entities.enums.SaleStatus.PAID
              and line.sale.saleType = com.aza.stationmanagement.entities.enums.SaleType.SHOP
              and line.sale.paidAt >= :from and line.sale.paidAt < :to
            group by line.shopItem.id
            order by sum(line.quantity) desc, sum(line.lineTotal) desc, line.shopItem.id asc
            """)
    List<TopProduct> findTopProducts(
            @org.springframework.data.repository.query.Param("stationId") Long stationId,
            @org.springframework.data.repository.query.Param("from") java.time.LocalDateTime from,
            @org.springframework.data.repository.query.Param("to") java.time.LocalDateTime to,
            org.springframework.data.domain.Pageable pageable);

    List<SaleLine> findAllBySaleIdOrderByIdAsc(Long saleId);
}
