package com.fintrack.notification;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Asks the Cloudflare Worker (POST {WORKER_URL}/notify) to send an email.
 * Never throws: a failed email must not break sign up or saving an expense.
 */
@Component
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final RestClient http;
    private final boolean enabled;

    @Autowired
    public NotificationClient(@Value("${app.worker.url:}") String workerUrl,
            @Value("${app.worker.secret:}") String workerSecret) {
        this(RestClient.builder().requestFactory(timeouts()), workerUrl, workerSecret);
    }

    NotificationClient(RestClient.Builder builder, String workerUrl, String workerSecret) {
        this.enabled = workerUrl != null && !workerUrl.isBlank();
        this.http = builder
            .baseUrl(enabled ? workerUrl.strip() : "http://localhost")
            .defaultHeader("Authorization", "Bearer " + workerSecret)
            .build();
        if (!enabled) {
            log.warn("WORKER_URL no está definido: los correos solo se registran en el log.");
        }
    }

    public void sendWelcome(String to, String name) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "WELCOME");
        body.put("to", to);
        body.put("name", name);
        send(body);
    }

    public void sendNewExpense(String to, String name, String description, BigDecimal amount, String category,
            LocalDate date) {
        Map<String, Object> expense = new LinkedHashMap<>();
        expense.put("description", description);
        expense.put("amount", amount.toPlainString());
        expense.put("category", category);
        expense.put("date", date.toString());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "NEW_EXPENSE");
        body.put("to", to);
        body.put("name", name);
        body.put("expense", expense);
        send(body);
    }

    private void send(Map<String, Object> body) {
        if (!enabled) {
            log.info("Correo {} no enviado (sin WORKER_URL).", body.get("type"));
            return;
        }
        try {
            http.post().uri("/notify").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
        } catch (RuntimeException ex) {
            log.warn("No se pudo enviar el correo {}: {}", body.get("type"), ex.getMessage());
        }
    }

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return factory;
    }
}
