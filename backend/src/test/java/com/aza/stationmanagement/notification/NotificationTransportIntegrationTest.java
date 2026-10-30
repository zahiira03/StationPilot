package com.aza.stationmanagement.notification;

import com.sun.net.httpserver.HttpServer;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.io.*;
import java.net.*;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationTransportIntegrationTest {
    @Test void deliversUtf8EmailToALocalSmtpServer() throws Exception {
        try (LocalSmtp smtp=new LocalSmtp()) {
            JavaMailSenderImpl sender=new JavaMailSenderImpl(); sender.setHost("127.0.0.1"); sender.setPort(smtp.port()); sender.setDefaultEncoding("UTF-8");
            sender.getJavaMailProperties().setProperty("mail.smtp.connectiontimeout","3000");
            sender.getJavaMailProperties().setProperty("mail.smtp.timeout","3000");
            @SuppressWarnings("unchecked") ObjectProvider<JavaMailSender> provider=mock(ObjectProvider.class);
            when(provider.getIfAvailable()).thenReturn(sender);
            EmailServiceImpl service=new EmailServiceImpl(provider);
            ReflectionTestUtils.setField(service,"from","alerts@example.test");
            var deliveries=mock(com.aza.stationmanagement.repository.NotificationDeliveryRepository.class);
            var users=mock(com.aza.stationmanagement.repository.AppUserRepository.class);
            NotificationService worker=new NotificationService(deliveries,users,service,mock(SmsService.class));
            ReflectionTestUtils.setField(worker,"emailEnabled",true);
            var delivery=new com.aza.stationmanagement.entities.NotificationDelivery();
            delivery.setChannel("EMAIL");delivery.setRecipient("admin@example.test");
            delivery.setSubject("Température anormale");delivery.setBody("Eau détectée : 2,5 %");
            when(deliveries.claimPending()).thenReturn(List.of(delivery));
            worker.deliver();
            assertThat(delivery.getDeliveredAt()).isNotNull();
            verify(deliveries).save(delivery);
            MimeMessage received=smtp.received.get(5,TimeUnit.SECONDS);
            assertThat(received.getSubject()).isEqualTo("Température anormale");
            assertThat(received.getContent().toString()).contains("Eau détectée : 2,5 %");
            assertThat(received.getAllRecipients()[0].toString()).isEqualTo("admin@example.test");
            assertThat(received.getFrom()[0].toString()).isEqualTo("alerts@example.test");
        }
    }

    @Test void missingMailConfigurationOrRecipientCannotReportSuccess() {
        @SuppressWarnings("unchecked") ObjectProvider<JavaMailSender> provider=mock(ObjectProvider.class);
        EmailServiceImpl service=new EmailServiceImpl(provider);
        assertThat(service.sendEmail("admin@example.test","Test","Body")).isFalse();
        assertThat(service.sendEmail(" ","Test","Body")).isFalse();
        verifyNoInteractions(provider);
    }

    @Test void submitsEncodedSmsFieldsAndParsesBooleanAcceptance() throws Exception {
        try (LocalTextbelt server=new LocalTextbelt(200,"{\"success\": true, \"textId\": \"local-test\"}")) {
            SmsServiceImpl service=sms(server);
            assertThat(service.sendSms("+212600000000","Température & eau : 2,5 %")).isTrue();
            String body=server.request.get();
            Map<String,String> fields=new HashMap<>();
            for(String entry:body.split("&")){String[] pair=entry.split("=",2);fields.put(pair[0],URLDecoder.decode(pair[1],StandardCharsets.UTF_8));}
            assertThat(fields).containsEntry("phone","+212600000000").containsEntry("message","Température & eau : 2,5 %").containsEntry("key","local-test-key");
        }
    }

    @Test void rejectsProviderFailureMalformedJsonAndNonBooleanSuccess() throws Exception {
        for(String response:List.of("{\"success\":false}","not-json","{\"success\":\"true\"}","{\"nested\":{\"success\":true},\"success\":false}")) {
            try(LocalTextbelt server=new LocalTextbelt(200,response)){assertThat(sms(server).sendSms("+212600000000","Test")).isFalse();}
        }
        try(LocalTextbelt server=new LocalTextbelt(503,"{\"success\":true}")){assertThat(sms(server).sendSms("+212600000000","Test")).isFalse();}
    }

    @Test void missingSmsKeyDoesNotContactTheProvider() throws Exception {
        try(LocalTextbelt server=new LocalTextbelt(200,"{\"success\":true}")) {
            SmsServiceImpl service=new SmsServiceImpl(JsonMapper.builder().build(),HttpClient.newHttpClient(),server.uri());
            assertThat(service.sendSms("+212600000000","Test")).isFalse();
            assertThat(server.request.get()).isNull();
        }
    }

    private SmsServiceImpl sms(LocalTextbelt server) {
        SmsServiceImpl service=new SmsServiceImpl(JsonMapper.builder().build(),HttpClient.newHttpClient(),server.uri());
        ReflectionTestUtils.setField(service,"key","local-test-key");return service;
    }

    private static class LocalTextbelt implements AutoCloseable {
        final AtomicReference<String> request=new AtomicReference<>();
        final HttpServer server;
        LocalTextbelt(int status,String response) throws IOException {
            server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            server.createContext("/text",exchange->{
                request.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
                byte[] bytes=response.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type","application/json");
                exchange.sendResponseHeaders(status,bytes.length);try(var out=exchange.getResponseBody()){out.write(bytes);}
            });server.start();
        }
        URI uri(){return URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/text");}
        public void close(){server.stop(0);}
    }

    private static class LocalSmtp implements AutoCloseable {
        final ServerSocket server=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"));
        final ExecutorService executor=Executors.newVirtualThreadPerTaskExecutor();
        final CompletableFuture<MimeMessage> received=new CompletableFuture<>();
        LocalSmtp() throws IOException {executor.submit(()->{
            try(Socket socket=server.accept()) {
                socket.setSoTimeout(5000);
                var input=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.ISO_8859_1));
                var output=new PrintWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.ISO_8859_1),true);
                send(output,"220 localhost SMTP test");String line;boolean data=false;StringBuilder raw=new StringBuilder();
                while((line=input.readLine())!=null) {
                    if(data){if(line.equals(".")){received.complete(new MimeMessage(Session.getInstance(new Properties()),new ByteArrayInputStream(raw.toString().getBytes(StandardCharsets.ISO_8859_1))));data=false;send(output,"250 accepted");}else raw.append(line.startsWith("..")?line.substring(1):line).append("\r\n");}
                    else if(line.startsWith("DATA")){data=true;send(output,"354 send message");}
                    else if(line.startsWith("QUIT")){send(output,"221 bye");break;}
                    else send(output,"250 OK");
                }
            }catch(Exception failure){received.completeExceptionally(failure);}
        });}
        private void send(PrintWriter output,String text){output.print(text+"\r\n");output.flush();}
        int port(){return server.getLocalPort();}
        public void close() throws IOException {server.close();executor.shutdownNow();}
    }
}
