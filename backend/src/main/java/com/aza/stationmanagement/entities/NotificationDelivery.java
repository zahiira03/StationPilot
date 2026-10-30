package com.aza.stationmanagement.entities;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Table(name="notification_deliveries") @Getter @Setter @NoArgsConstructor
public class NotificationDelivery {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long alertId;
 @Column(nullable=false,length=10) private String channel;
 @Column(nullable=false,length=255) private String recipient;
 @Column(nullable=false,length=200) private String subject;
 @Column(nullable=false,columnDefinition="text") private String body;
 @Column(nullable=false) private int attempts;
 @Column(nullable=false) private Instant nextAttemptAt;
 private Instant deliveredAt;
}
