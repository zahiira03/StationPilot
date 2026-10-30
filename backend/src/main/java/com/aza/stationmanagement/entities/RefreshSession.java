package com.aza.stationmanagement.entities;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
@Entity @Table(name="refresh_sessions") @Getter @Setter @NoArgsConstructor
public class RefreshSession {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=64) private String tokenHash;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private AppUser user;
 @Column(nullable=false) private long tokenVersion;
 @Column(nullable=false) private Instant expiresAt;
 @Column(nullable=false) private boolean consumed;
}
