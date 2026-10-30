
package com.aza.stationmanagement;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.repository.*;
import com.aza.stationmanagement.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(properties="app.bootstrap.admin-key=test-bootstrap-key") @ActiveProfiles("test")
class SessionSecurityIntegrationTest {
 @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
 @Autowired com.aza.stationmanagement.controller.BootstrapController bootstrap;
 @Autowired RefreshSessionService sessions;
 @Autowired RefreshSessionRepository tokens;
 @Autowired AppUserRepository users;
 @Autowired StationRepository stations;
 @Autowired LoginAttemptService attempts;
 private AppUser user(){
  String code=java.util.UUID.randomUUID().toString();
  Station station=new Station();station.setCode(code);station.setName("Test station");stations.save(station);
  AppUser u=new AppUser();u.setCode(code);u.setUsername(code);u.setEmail(code+"@example.test");u.setFirstName("Test");u.setLastName("User");u.setPassword("encoded");u.setRole(RoleType.ADMIN);u.setUserStatus(UserStatus.ACTIVE);u.setStation(station);return users.save(u);
 }
 @Test void bootstrapCreatesAnAdministratorWhoOwnsTheNewStation(){
  jdbc.execute("CREATE SEQUENCE IF NOT EXISTS app_user_code_seq START WITH 1");
  String code=java.util.UUID.randomUUID().toString();
  var request=new com.aza.stationmanagement.controller.BootstrapController.Request(code,"New station",code,code+"@example.test","First","Last","Secure!Pass123",null);
  assertThatThrownBy(()->bootstrap.create("wrong-key",request)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
  var result=bootstrap.create("test-bootstrap-key",request);
  AppUser admin=users.findById(result.administratorId()).orElseThrow();
  assertThat(admin.getRole()).isEqualTo(RoleType.ADMIN);assertThat(admin.isMustChangePassword()).isTrue();
  assertThat(stations.findById(result.stationId()).orElseThrow().getCreatedBy().getId()).isEqualTo(admin.getId());
 }
 @Test void rotationReplayRevocationSurvivesTransactionBoundary(){
  AppUser user=user();var first=sessions.issue(user.getId());
  assertThat(tokens.findAll()).noneMatch(t->t.getTokenHash().equals(first.refreshToken()));
  var second=sessions.rotate(first.refreshToken());assertThat(second).isNotNull();
  assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
  assertThat(sessions.rotate(first.refreshToken())).isNull();
  assertThat(users.findById(user.getId()).orElseThrow().getTokenVersion()).isEqualTo(1);
  assertThat(sessions.rotate(second.refreshToken())).isNull();
 }
 @Test void passwordVersionAndLogoutInvalidateRefreshSessions(){
  AppUser u=user();var first=sessions.issue(u.getId());u.setTokenVersion(1);users.save(u);
  assertThat(sessions.rotate(first.refreshToken())).isNull();
  var second=sessions.issue(u.getId());sessions.logout(second.refreshToken());
  assertThat(sessions.rotate(second.refreshToken())).isNull();
 }
 @Test void repeatedFailuresSuspendAndInvalidateCredentials(){
  AppUser u=user();var session=sessions.issue(u.getId());
  for(int i=0;i<5;i++)attempts.failed(u.getUsername());
  AppUser suspended=users.findById(u.getId()).orElseThrow();
  assertThat(suspended.getUserStatus()).isEqualTo(UserStatus.SUSPENDED);
  assertThat(suspended.getFailedLoginAttempts()).isEqualTo(5);
  assertThat(sessions.rotate(session.refreshToken())).isNull();
 }
 @Test void successfulLoginResetsFailures(){AppUser u=user();attempts.failed(u.getUsername());attempts.succeeded(u.getUsername());assertThat(users.findById(u.getId()).orElseThrow().getFailedLoginAttempts()).isZero();}
 @Test void passwordPolicyRejectsWeakAndOversizedBcryptInputs(){
  assertThatThrownBy(()->PasswordPolicy.validate("123456789")).isInstanceOf(RuntimeException.class);
  assertThatThrownBy(()->PasswordPolicy.validate("A1!"+"a".repeat(73))).isInstanceOf(RuntimeException.class);
  assertThatCode(()->PasswordPolicy.validate("Secure!Pass123")).doesNotThrowAnyException();
 }
}
