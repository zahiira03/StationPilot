package com.aza.stationmanagement.security;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.entities.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.*;
@Service @RequiredArgsConstructor
public class LoginAttemptService {
 private final AppUserRepository users;
 @Value("${app.security.max-failed-login-attempts:5}") private int maximum=5;
 @Transactional(propagation=Propagation.REQUIRES_NEW)
 public void failed(String username) {
  users.lockByUsername(username).ifPresent(u->{
   if(u.getUserStatus()!=UserStatus.ACTIVE) return;
   u.setFailedLoginAttempts(u.getFailedLoginAttempts()+1);
   if(u.getFailedLoginAttempts()>=maximum) {u.setUserStatus(UserStatus.SUSPENDED);u.setTokenVersion(u.getTokenVersion()+1);}
   users.save(u);
  });
 }
 @Transactional(propagation=Propagation.REQUIRES_NEW)
 public void succeeded(String username) {users.lockByUsername(username).ifPresent(u->{u.setFailedLoginAttempts(0);users.save(u);});}
}
