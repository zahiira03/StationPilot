package com.aza.stationmanagement.entities;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
@Entity @Table(name="administrative_audits") @Getter @Setter @NoArgsConstructor
public class AdministrativeAudit {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long actorUserId;
 private Long stationId;
 @Column(nullable=false,length=80) private String action;
 @Column(nullable=false,length=80) private String entityType;
 private Long entityId;
 @Column(nullable=false) private LocalDateTime createdAt;
}
