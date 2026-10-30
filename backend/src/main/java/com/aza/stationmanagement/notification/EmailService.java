package com.aza.stationmanagement.notification;

public interface EmailService {
    boolean sendEmail(String recipient, String subject, String body);
}
