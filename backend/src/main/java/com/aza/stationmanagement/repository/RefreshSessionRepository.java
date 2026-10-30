package com.aza.stationmanagement.repository;
import com.aza.stationmanagement.entities.RefreshSession;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface RefreshSessionRepository extends JpaRepository<RefreshSession,Long> {
 long deleteByExpiresAtBefore(java.time.Instant cutoff);
 Optional<RefreshSession> findByTokenHash(String tokenHash);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select r from RefreshSession r where r.tokenHash=:hash")
 Optional<RefreshSession> lockByHash(String hash);
 @Modifying @Query("update RefreshSession r set r.consumed=true where r.user.id=:id") void revokeForUser(Long id);
}
