package com.aza.stationmanagement.notification;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class SmsServiceImpl implements SmsService {
    private final ObjectMapper mapper;
    private final HttpClient client;
    private final URI endpoint;

    @Value("${app.notifications.textbelt-key:${app.sms.textbelt-key:}}")
    private String key = "";

    @Autowired
    public SmsServiceImpl(ObjectMapper mapper) {
        this(mapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                URI.create("https://textbelt.com/text"));
    }

    // Package-scoped seam for transport tests; production endpoint cannot be changed by a request.
    SmsServiceImpl(ObjectMapper mapper, HttpClient client, URI endpoint) {
        this.mapper = mapper;
        this.client = client;
        this.endpoint = endpoint;
    }

    @Override
    public boolean sendSms(String recipient, String message) {
        if (recipient == null || recipient.isBlank() || key.isBlank()) return false;
        String body = "phone=" + encode(recipient) + "&message=" + encode(message) + "&key=" + encode(key);
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return false;
            var result = mapper.readTree(response.body());
            var success = result.get("success");
            return success != null && success.isBoolean() && success.booleanValue();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception failure) {
            return false;
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
