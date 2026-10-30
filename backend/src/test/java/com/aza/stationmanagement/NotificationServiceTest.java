
package com.aza.stationmanagement;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.notification.*;
import com.aza.stationmanagement.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.time.Instant;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
 @Mock NotificationDeliveryRepository deliveries;@Mock AppUserRepository users;
 @Mock ObjectProvider<JavaMailSender> mail;@Mock JavaMailSender sender;
 @InjectMocks NotificationService service;
 @Test void disabledChannelsNeverContactProviders(){service.deliver();verifyNoInteractions(mail,deliveries);}
 @Test void queuesOnlyActiveAdministrators(){
  ReflectionTestUtils.setField(service,"emailEnabled",true);
  AppUser admin=new AppUser();admin.setRole(RoleType.ADMIN);admin.setUserStatus(UserStatus.ACTIVE);admin.setEmail("admin@example.test");
  AppUser cashier=new AppUser();cashier.setRole(RoleType.CASHIER);cashier.setUserStatus(UserStatus.ACTIVE);
  when(users.findAllByStationIdOrderByLastNameAscFirstNameAsc(1L)).thenReturn(List.of(admin,cashier));
  service.queue(new AlertRaised(1L,1L,"LOW_STOCK","LOW","Stock bas","Demo"));
  verify(deliveries,times(1)).save(any());verifyNoInteractions(mail);
 }
 @Test void deliveryFailureIsRetriedWithoutMarkingSuccess(){
  ReflectionTestUtils.setField(service,"emailEnabled",true);ReflectionTestUtils.setField(service,"from","alerts@example.test");
  NotificationDelivery d=new NotificationDelivery();d.setChannel("EMAIL");d.setRecipient("admin@example.test");d.setSubject("Alerte");d.setBody("Test");
  when(deliveries.claimPending()).thenReturn(List.of(d));when(mail.getIfAvailable()).thenReturn(sender);
  doThrow(new org.springframework.mail.MailSendException("test failure")).when(sender).send(any(SimpleMailMessage.class));
  service.deliver();assertThat(d.getAttempts()).isEqualTo(1);assertThat(d.getDeliveredAt()).isNull();assertThat(d.getNextAttemptAt()).isAfter(Instant.now());verify(deliveries).save(d);
 }

 @Test void smsSuccessIsParsedWithoutContactingAnExternalProvider() throws Exception {
  ReflectionTestUtils.setField(service,"smsEnabled",true);ReflectionTestUtils.setField(service,"smsKey","test-key");
  java.net.http.HttpClient http=mock(java.net.http.HttpClient.class);
  @SuppressWarnings("unchecked") java.net.http.HttpResponse<String> response=mock(java.net.http.HttpResponse.class);
  ReflectionTestUtils.setField(service,"http",http);
  when(response.statusCode()).thenReturn(200);when(response.body()).thenReturn("{\"success\" : true}");
  when(http.send(any(java.net.http.HttpRequest.class),org.mockito.ArgumentMatchers.<java.net.http.HttpResponse.BodyHandler<String>>any())).thenReturn(response);
  NotificationDelivery d=new NotificationDelivery();d.setChannel("SMS");d.setRecipient("+212600000000");d.setSubject("Alerte");d.setBody("Test");
  when(deliveries.claimPending()).thenReturn(List.of(d));service.deliver();
  assertThat(d.getDeliveredAt()).isNotNull();assertThat(d.getAttempts()).isEqualTo(1);
 }

 @Test void successfulEmailMarksTheOutboxEntryDelivered(){
  ReflectionTestUtils.setField(service,"emailEnabled",true);ReflectionTestUtils.setField(service,"from","alerts@example.test");
  NotificationDelivery d=new NotificationDelivery();d.setChannel("EMAIL");d.setRecipient("admin@example.test");d.setSubject("Alerte");d.setBody("Test");
  when(deliveries.claimPending()).thenReturn(List.of(d));when(mail.getIfAvailable()).thenReturn(sender);
  service.deliver();assertThat(d.getDeliveredAt()).isNotNull();verify(sender).send(any(SimpleMailMessage.class));
 }
}
