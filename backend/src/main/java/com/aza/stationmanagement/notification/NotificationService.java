package com.aza.stationmanagement.notification;
import com.aza.stationmanagement.entities.*;
import com.aza.stationmanagement.entities.enums.*;
import com.aza.stationmanagement.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.*;
import java.time.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
@Service @RequiredArgsConstructor
public class NotificationService {
 private final NotificationDeliveryRepository deliveries;
 private final AppUserRepository users;
 private final ObjectProvider<JavaMailSender> mail;
 @Value("${app.notifications.email-enabled:false}") private boolean emailEnabled;
 @Value("${app.notifications.sms-enabled:false}") private boolean smsEnabled;
 @Value("${app.notifications.from:}") private String from="";
 @Value("${app.notifications.textbelt-key:}") private String smsKey="";
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
 @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
 public void queue(AlertRaised alert){
  users.findAllByStationIdOrderByLastNameAscFirstNameAsc(alert.stationId()).stream()
   .filter(u->u.getRole()==RoleType.ADMIN && u.getUserStatus()==UserStatus.ACTIVE)
   .forEach(u->{if(emailEnabled && u.getEmail()!=null)queue(alert,"EMAIL",u.getEmail());if(smsEnabled && u.getPhone()!=null && !u.getPhone().isBlank())queue(alert,"SMS",u.getPhone());});
 }
 private void queue(AlertRaised a,String channel,String recipient){
  NotificationDelivery d=new NotificationDelivery();d.setAlertId(a.id());d.setChannel(channel);d.setRecipient(recipient);
  d.setSubject("StationPilot - "+a.title());d.setBody(a.message());d.setNextAttemptAt(Instant.now());deliveries.save(d);
 }
 @Scheduled(fixedDelayString="${app.notifications.poll-ms:10000}") @Transactional
 public void deliver(){
  if(!emailEnabled && !smsEnabled)return;
  for(NotificationDelivery d:deliveries.claimPending()){
   if((d.getChannel().equals("EMAIL")&&!emailEnabled)||(d.getChannel().equals("SMS")&&!smsEnabled))continue;
   d.setAttempts(d.getAttempts()+1);
   try {
    if(d.getChannel().equals("EMAIL")) {
     JavaMailSender sender=mail.getIfAvailable();if(sender==null || from.isBlank())throw new IllegalStateException("Mail is not configured");
     SimpleMailMessage message=new SimpleMailMessage();message.setFrom(from);message.setTo(d.getRecipient());message.setSubject(d.getSubject());message.setText(d.getBody());sender.send(message);
    }else{
     if(smsKey.isBlank())throw new IllegalStateException("SMS is not configured");
     String body="phone="+encode(d.getRecipient())+"&message="+encode(d.getSubject()+" - "+d.getBody())+"&key="+encode(smsKey);
     HttpRequest request=HttpRequest.newBuilder(URI.create("https://textbelt.com/text")).timeout(Duration.ofSeconds(10)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build();
     HttpResponse<String> response=http.send(request,HttpResponse.BodyHandlers.ofString());
     if(response.statusCode()!=200 || !response.body().matches("(?s).*\"success\"\s*:\s*true.*"))throw new IllegalStateException("SMS delivery was rejected");
    }
    d.setDeliveredAt(Instant.now());
   }catch(Exception error){if(error instanceof InterruptedException)Thread.currentThread().interrupt();d.setNextAttemptAt(Instant.now().plusSeconds(30L << Math.min(d.getAttempts(),5)));}
   deliveries.save(d);
  }
 }
 private String encode(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
}
