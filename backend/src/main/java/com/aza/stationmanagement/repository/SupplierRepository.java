package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.aza.stationmanagement.entities.enums.SupplierStatus;
import java.util.List;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
 boolean existsByCode(String code);
 boolean existsByCodeAndIdNot(String code,Long id);
 List<Supplier> findAllByOrderByCompanyNameAsc();
 List<Supplier> findAllBySupplierStatusOrderByCompanyNameAsc(SupplierStatus status);
}
