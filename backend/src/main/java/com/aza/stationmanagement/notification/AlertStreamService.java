package com.aza.stationmanagement.notification;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.event.*;
import java.util.concurrent.*;
import java.util.*;
@Service
public class AlertStreamService {
 private record Client(Long user,Long station,SseEmitter emitter) {}
 private final List<Client> clients=new CopyOnWriteArrayList<>();
 public synchronized SseEmitter subscribe(Long user,Long station) {
  if(clients.stream().filter(c->c.user.equals(user)).count()>=5)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS);
  SseEmitter emitter=new SseEmitter(55000L);Client client=new Client(user,station,emitter);clients.add(client);
  emitter.onCompletion(()->clients.remove(client));emitter.onTimeout(()->{clients.remove(client);emitter.complete();});emitter.onError(e->clients.remove(client));
  try{emitter.send(SseEmitter.event().name("connected").data("ready"));}catch(Exception e){clients.remove(client);emitter.complete();}
  return emitter;
 }
 @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
 public void raised(AlertRaised alert){for(Client client:clients)if(client.station.equals(alert.stationId()))send(client,"new-alert",alert);}
 @Scheduled(fixedDelay=15000) public void heartbeat(){for(Client c:clients)send(c,"heartbeat","keepalive");}
 private void send(Client c,String event,Object payload){try{c.emitter.send(SseEmitter.event().name(event).data(payload));}catch(Exception e){clients.remove(c);c.emitter.complete();}}
}
