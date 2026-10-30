package com.aza.stationmanagement.security;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.UserStatus;
import com.aza.stationmanagement.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
@Service @RequiredArgsConstructor
public class RefreshSessionService {
 private final RefreshSessionRepository sessions;
 private final AppUserRepository users;
 private final JwtService jwt;
 @Value("${app.security.refresh-days:7}") private int days=7;
 public record Tokens(String accessToken,String refreshToken,boolean mustChangePassword) {}
 public static String hash(String value) {
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}
  catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
 }
 @org.springframework.scheduling.annotation.Scheduled(fixedDelay=3600000)
 @Transactional public void removeExpired(){sessions.deleteByExpiresAtBefore(Instant.now());}
 @Transactional
 public Tokens issue(Long userId) {
  AppUser user=users.findById(userId).orElseThrow();
  if(user.getUserStatus()!=UserStatus.ACTIVE)throw new org.springframework.security.authentication.BadCredentialsException("Account is not active");
  return create(user);
 }
 private Tokens create(AppUser user) {
  byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);
  String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  RefreshSession session=new RefreshSession();session.setTokenHash(hash(raw));session.setUser(user);
  session.setTokenVersion(user.getTokenVersion());session.setExpiresAt(Instant.now().plus(Duration.ofDays(days)));
  sessions.save(session);
  CustomUserDetails details=new CustomUserDetails(user);
  String access=jwt.generateToken(new UsernamePasswordAuthenticationToken(details,null,details.getAuthorities()));
  return new Tokens(access,raw,user.isMustChangePassword());
 }
 // Return failure, rather than throw inside the transaction: replay revocation must commit.
 @Transactional
 public Tokens rotate(String raw) {
  if(raw==null || raw.length()>200) return null;
  RefreshSession observed=sessions.findByTokenHash(hash(raw)).orElse(null);
  if(observed==null)return null;
  AppUser user=users.lockById(observed.getUser().getId()).orElseThrow();
  RefreshSession session=sessions.lockByHash(hash(raw)).orElseThrow();
  if(session.isConsumed()) {
   sessions.revokeForUser(user.getId());user.setTokenVersion(user.getTokenVersion()+1);users.save(user);return null;
  }
  if(session.getExpiresAt().isBefore(Instant.now()) || user.getUserStatus()!=UserStatus.ACTIVE
    || session.getTokenVersion()!=user.getTokenVersion()) return null;
  session.setConsumed(true);sessions.save(session);
  return create(user);
 }
 @Transactional
 public void logout(String raw) {
  if(raw==null || raw.length()>200)return;
  sessions.findByTokenHash(hash(raw)).ifPresent(observed->{
   AppUser u=users.lockById(observed.getUser().getId()).orElseThrow();
   RefreshSession s=sessions.lockByHash(hash(raw)).orElseThrow();
   if(!s.isConsumed()){sessions.revokeForUser(u.getId());u.setTokenVersion(u.getTokenVersion()+1);users.save(u);}
  });
 }
}
