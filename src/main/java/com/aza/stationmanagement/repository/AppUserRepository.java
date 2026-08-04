package com.aza.stationmanagement.repository;

import com.aza.stationmanagement.entities.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Long> {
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
}
