package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.ReceptionDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.aza.stationmanagement.entities.enums.DeliveryStatus;
import java.util.Collection;

@Repository
public interface ReceptionDetailRepository extends JpaRepository<ReceptionDetail, Long> {
 boolean existsByDeliveryReceiptIdAndTankId(Long receiptId,Long tankId);
 boolean existsByTankIdAndDeliveryReceiptDeliveryStatusIn(Long tankId, Collection<DeliveryStatus> statuses);
}
