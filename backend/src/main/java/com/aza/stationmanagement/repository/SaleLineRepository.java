package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.SaleLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SaleLineRepository extends JpaRepository<SaleLine, Long> {

    List<SaleLine> findAllBySaleIdOrderByIdAsc(Long saleId);
}
