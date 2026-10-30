package com.aza.stationmanagement.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {
    private final ObjectProvider<JavaMailSender> mail;

    @Value("${app.notifications.from:${spring.mail.username:}}")
    private String from = "";

    @Override
    public boolean sendEmail(String recipient, String subject, String body) {
        if (recipient == null || recipient.isBlank() || from.isBlank()) return false;
        JavaMailSender sender = mail.getIfAvailable();
        if (sender == null) return false;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        try {
            sender.send(message);
            return true;
        } catch (org.springframework.mail.MailException failure) {
            return false;
        }
    }
}
