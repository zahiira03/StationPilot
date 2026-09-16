package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.DeliveryReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.aza.stationmanagement.entities.enums.DeliveryStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Lock;
import java.util.*;

@Repository
public interface DeliveryReceiptRepository extends JpaRepository<DeliveryReceipt, Long> {
 boolean existsBySupplierIdAndSupplierDeliveryNote(Long supplierId,String note);
 Page<DeliveryReceipt> findAllByStationIdOrderByCreatedAtDesc(Long stationId,Pageable pageable);
 @Lock(LockModeType.PESSIMISTIC_WRITE) Optional<DeliveryReceipt> findWithLockById(Long id);
}
