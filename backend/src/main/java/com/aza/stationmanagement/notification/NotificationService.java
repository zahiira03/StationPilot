package com.aza.stationmanagement.notification;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.*;
import java.time.*;
@Service @RequiredArgsConstructor
public class NotificationService {
 private final NotificationDeliveryRepository deliveries;
 private final AppUserRepository users;
 private final EmailService email;
 private final SmsService sms;
 @Value("${app.notifications.email-enabled:false}") private boolean emailEnabled;
 @Value("${app.notifications.sms-enabled:false}") private boolean smsEnabled;
 @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
 public void queue(AlertRaised alert){
  users.findAllByStationIdOrderByLastNameAscFirstNameAsc(alert.stationId()).stream()
   .filter(u->u.getRole()==RoleType.ADMIN && u.getUserStatus()==UserStatus.ACTIVE)
   .forEach(u->{if(emailEnabled && u.getEmail()!=null)queue(alert,"EMAIL",u.getEmail());if(smsEnabled && u.getPhone()!=null && !u.getPhone().isBlank())queue(alert,"SMS",u.getPhone());});
 }
 private void queue(AlertRaised a,String channel,String recipient){
  NotificationDelivery d=new NotificationDelivery();d.setAlertId(a.id());d.setChannel(channel);d.setRecipient(recipient);
  d.setSubject("StationPilot - "+a.severity()+" - "+a.title());d.setBody(a.message()+"\n\nStation : "+a.stationId()+"\nType : "+a.type()+"\nGravité : "+a.severity());d.setNextAttemptAt(Instant.now());deliveries.save(d);
 }
 @Scheduled(fixedDelayString="${app.notifications.poll-ms:10000}") @Transactional
 public void deliver(){
  if(!emailEnabled && !smsEnabled)return;
  for(NotificationDelivery d:deliveries.claimPending()){
   if((d.getChannel().equals("EMAIL")&&!emailEnabled)||(d.getChannel().equals("SMS")&&!smsEnabled))continue;
   d.setAttempts(d.getAttempts()+1);
   try {
    boolean accepted;
    if(d.getChannel().equals("EMAIL")) {
     accepted=email.sendEmail(d.getRecipient(),d.getSubject(),d.getBody());
    } else if(d.getChannel().equals("SMS")) {
     accepted=sms.sendSms(d.getRecipient(),d.getSubject()+" - "+d.getBody());
    } else {
     accepted=false;
    }
    if(!accepted) throw new IllegalStateException("Notification transport did not accept delivery");
    d.setDeliveredAt(Instant.now());
   }catch(Exception error){if(error instanceof InterruptedException)Thread.currentThread().interrupt();d.setNextAttemptAt(Instant.now().plusSeconds(30L << Math.min(d.getAttempts(),5)));}
   deliveries.save(d);
  }
 }
}
