package com.aza.stationmanagement;

import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.notification.*;
import com.aza.stationmanagement.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.time.Instant;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock NotificationDeliveryRepository deliveries;
    @Mock AppUserRepository users;
    @Mock EmailService email;
    @Mock SmsService sms;
    @InjectMocks NotificationService service;

    @Test void disabledChannelsNeverContactProviders() {
        service.deliver(); verifyNoInteractions(email, sms, deliveries);
    }
    @Test void queuesOnlyActiveAdministrators() {
        ReflectionTestUtils.setField(service,"emailEnabled",true);
        AppUser admin=new AppUser(); admin.setRole(RoleType.ADMIN); admin.setUserStatus(UserStatus.ACTIVE); admin.setEmail("admin@example.test");
        AppUser cashier=new AppUser(); cashier.setRole(RoleType.CASHIER); cashier.setUserStatus(UserStatus.ACTIVE);
        when(users.findAllByStationIdOrderByLastNameAscFirstNameAsc(1L)).thenReturn(List.of(admin,cashier));
        service.queue(new AlertRaised(1L,1L,"LOW_STOCK","LOW","Stock bas","Demo"));
        ArgumentCaptor<NotificationDelivery> capture=ArgumentCaptor.forClass(NotificationDelivery.class);
        verify(deliveries).save(capture.capture());
        assertThat(capture.getValue().getBody()).contains("Station : 1", "LOW_STOCK");
        verifyNoInteractions(email,sms);
    }
    @Test void deliveryFailureIsRetriedWithoutMarkingSuccess() {
        ReflectionTestUtils.setField(service,"emailEnabled",true);
        NotificationDelivery d=delivery("EMAIL");
        when(deliveries.claimPending()).thenReturn(List.of(d));
        when(email.sendEmail(d.getRecipient(),d.getSubject(),d.getBody())).thenReturn(false);
        service.deliver();
        assertThat(d.getAttempts()).isEqualTo(1); assertThat(d.getDeliveredAt()).isNull();
        assertThat(d.getNextAttemptAt()).isAfter(Instant.now()); verify(deliveries).save(d);
    }
    @Test void successfulEmailMarksTheOutboxEntryDelivered() {
        ReflectionTestUtils.setField(service,"emailEnabled",true);
        NotificationDelivery d=delivery("EMAIL"); when(deliveries.claimPending()).thenReturn(List.of(d));
        when(email.sendEmail(d.getRecipient(),d.getSubject(),d.getBody())).thenReturn(true);
        service.deliver(); assertThat(d.getDeliveredAt()).isNotNull();
    }
    @Test void smsIsDelegatedAndItsRejectionIsNotMarkedDelivered() {
        ReflectionTestUtils.setField(service,"smsEnabled",true);
        NotificationDelivery d=delivery("SMS"); when(deliveries.claimPending()).thenReturn(List.of(d));
        when(sms.sendSms(d.getRecipient(),"Alerte - Test")).thenReturn(false);
        service.deliver(); assertThat(d.getDeliveredAt()).isNull(); assertThat(d.getAttempts()).isEqualTo(1);
    }
    private NotificationDelivery delivery(String channel) {
        NotificationDelivery d=new NotificationDelivery(); d.setChannel(channel); d.setRecipient("test@example.test"); d.setSubject("Alerte"); d.setBody("Test"); return d;
    }
}
