package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {
    boolean existsByCashierId(Long cashierId);
}
