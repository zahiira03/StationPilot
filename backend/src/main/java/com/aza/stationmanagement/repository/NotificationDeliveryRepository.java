package com.aza.stationmanagement.repository;
import com.aza.stationmanagement.entities.NotificationDelivery;
import org.springframework.data.jpa.repository.*;
import java.util.List;
public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery,Long> {
 @Query(value="select * from notification_deliveries where delivered_at is null and attempts<5 and next_attempt_at<=current_timestamp order by id limit 10 for update skip locked",nativeQuery=true)
 List<NotificationDelivery> claimPending();
}
