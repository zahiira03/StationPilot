package com.aza.stationmanagement.notification;

public interface SmsService {
    boolean sendSms(String recipient, String message);
}
