package com.aza.stationmanagement.controller;
import com.aza.stationmanagement.dto.auth.*;
import com.aza.stationmanagement.service.AuthenticationService;
import com.aza.stationmanagement.security.RefreshSessionService;
import com.aza.stationmanagement.security.CustomUserDetails;
import com.aza.stationmanagement.repository.AppUserRepository;
import com.aza.stationmanagement.utils.StringNormalizer;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.authentication.BadCredentialsException;
import java.time.Duration;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthenticationController {
 private final AuthenticationService authentication;
 private final RefreshSessionService refresh;
 private final AppUserRepository users;
 @Value("${app.security.cookie-secure:false}") private boolean secure;
 @Value("${app.security.refresh-days:7}") private int days=7;
 @Value("${app.security.browser-origins:http://localhost:4200,http://127.0.0.1:4200}") private String origins;
 private static final String COOKIE="sp_refresh";
 @PostMapping("/login") public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO dto,HttpServletRequest request) {
  checkOrigin(request);
  LoginResponseDTO response=authentication.login(dto);
  Long id=users.findByUsername(StringNormalizer.normalizeUsername(dto.username())).orElseThrow().getId();
  var tokens=refresh.issue(id);
  return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,cookie(tokens.refreshToken(),Duration.ofDays(days)))
   .header(HttpHeaders.CACHE_CONTROL,"no-store").body(new LoginResponseDTO(tokens.accessToken(),"Bearer",3600,tokens.mustChangePassword()));
 }
 @PostMapping("/refresh") public ResponseEntity<LoginResponseDTO> rotate(@CookieValue(name=COOKIE,required=false) String raw,HttpServletRequest request) {
  checkOrigin(request);var tokens=refresh.rotate(raw);
  if(tokens==null)return ResponseEntity.status(401).header(HttpHeaders.SET_COOKIE,cookie("",Duration.ZERO)).build();
  return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,cookie(tokens.refreshToken(),Duration.ofDays(days)))
   .header(HttpHeaders.CACHE_CONTROL,"no-store").body(new LoginResponseDTO(tokens.accessToken(),"Bearer",3600,tokens.mustChangePassword()));
 }
 @PostMapping("/logout") public ResponseEntity<Void> logout(@CookieValue(name=COOKIE,required=false) String raw,HttpServletRequest request) {
  checkOrigin(request);refresh.logout(raw);
  return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE,cookie("",Duration.ZERO)).build();
 }
 private String cookie(String value,Duration age){return ResponseCookie.from(COOKIE,value).httpOnly(true).secure(secure).sameSite("Strict").path("/api/auth").maxAge(age).build().toString();}
 private void checkOrigin(HttpServletRequest request){
  String origin=request.getHeader("Origin");
  if(origin==null)return;
  String self=request.getScheme()+"://"+request.getServerName()+((request.getServerPort()==80||request.getServerPort()==443)?"":":"+request.getServerPort());
  if(!origin.equals(self) && java.util.Arrays.stream(origins.split(",")).map(String::trim).noneMatch(origin::equals))
   throw new org.springframework.security.access.AccessDeniedException("Origin is not allowed");
 }
}
