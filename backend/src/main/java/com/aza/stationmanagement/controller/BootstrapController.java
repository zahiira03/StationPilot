package com.aza.stationmanagement.controller;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.PasswordPolicy;
import com.aza.stationmanagement.service.AdministrativeAuditService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.AccessDeniedException;
import com.aza.stationmanagement.exception.ResourceAlreadyExistsException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
@RestController @RequestMapping("/api/bootstrap") @RequiredArgsConstructor
public class BootstrapController {
 private final StationRepository stations;
 private final AppUserRepository users;
 private final PasswordEncoder encoder;
 private final AdministrativeAuditService audit;
 @Value("${app.bootstrap.admin-key:}") private String key="";
 public record Request(@NotBlank @Size(max=50) String stationCode,@NotBlank @Size(max=100) String stationName,
  @NotBlank @Size(max=100) String username,@NotBlank @Email @Size(max=150) String email,
  @NotBlank @Size(max=100) String firstName,@NotBlank @Size(max=100) String lastName,
  @NotBlank @Size(max=72) String password,@Valid Address address) {}
 public record Result(Long stationId,Long administratorId) {}
 @PostMapping("/station") @ResponseStatus(HttpStatus.CREATED) @Transactional
 public Result create(@RequestHeader(name="X-Bootstrap-Key",required=false) String supplied,@Valid @RequestBody Request request){
  if(key.isBlank() || supplied==null || !MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8)))throw new AccessDeniedException("Bootstrap is disabled or key is invalid");
  PasswordPolicy.validate(request.password());
  String code=com.aza.stationmanagement.utils.StringNormalizer.normalizeIdentifier(request.stationCode());
  String username=com.aza.stationmanagement.utils.StringNormalizer.normalizeUsername(request.username());
  String email=request.email().trim().toLowerCase(java.util.Locale.ROOT);
  if(stations.existsByCode(code)||users.existsByUsername(username)||users.existsByEmail(email))throw new ResourceAlreadyExistsException("Station or administrator already exists");
  Station station=new Station();station.setCode(code);station.setName(request.stationName().trim());station.setAddress(request.address());stations.save(station);
  AppUser admin=new AppUser();admin.setCode(code+"-USR-"+users.nextCodeSequenceValue());admin.setUsername(username);admin.setEmail(email);
  admin.setFirstName(request.firstName().trim());admin.setLastName(request.lastName().trim());admin.setPassword(encoder.encode(request.password()));
  admin.setRole(RoleType.ADMIN);admin.setUserStatus(UserStatus.ACTIVE);admin.setMustChangePassword(true);admin.setStation(station);admin.setAddress(request.address());users.save(admin);
  station.setCreatedBy(admin);stations.save(station);
  audit.record(null,station.getId(),"STATION_BOOTSTRAPPED","Station",station.getId());
  return new Result(station.getId(),admin.getId());
 }
}
