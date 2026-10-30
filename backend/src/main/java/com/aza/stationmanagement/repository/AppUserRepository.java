package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import com.aza.stationmanagement.entities.enums.RoleType;
import com.aza.stationmanagement.entities.enums.UserStatus;
import org.springframework.data.jpa.repository.Query;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.username=:username")
    Optional<AppUser> lockByUsername(String username);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.id=:id")
    Optional<AppUser> lockById(Long id);
    boolean existsByStationId(Long stationId);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code, Long id);
    boolean existsByUsername(String username);
    boolean existsByUsernameAndIdNot(String username, Long id);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    List<AppUser> findAllByStationIdOrderByLastNameAscFirstNameAsc(Long stationId);
    List<AppUser> findAllByOrderByLastNameAscFirstNameAsc();
    Optional<AppUser> findByUsername(String username);
    long countByStationIdAndRoleAndUserStatus(Long stationId, RoleType role, UserStatus status);

    @Query(value = "select nextval('app_user_code_seq')", nativeQuery = true)
    long nextCodeSequenceValue();
}
