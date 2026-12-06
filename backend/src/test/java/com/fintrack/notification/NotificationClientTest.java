package com.fintrack.notification;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class NotificationClientTest {

    private static final String URL = "https://worker.example.dev";

    @Test
    void sendsTheWelcomeEmailWithTheSecret() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        NotificationClient client = new NotificationClient(builder, URL, "s3cret");
        server.expect(requestTo(URL + "/notify"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer s3cret"))
            .andExpect(jsonPath("$.type").value("WELCOME"))
            .andExpect(jsonPath("$.to").value("ana@mail.com"))
            .andExpect(jsonPath("$.name").value("Ana"))
            .andRespond(withStatus(HttpStatus.ACCEPTED));

        client.sendWelcome("ana@mail.com", "Ana");

        server.verify();
    }

    @Test
    void sendsTheNewExpenseEmailWithItsData() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        NotificationClient client = new NotificationClient(builder, URL, "s3cret");
        server.expect(requestTo(URL + "/notify"))
            .andExpect(jsonPath("$.type").value("NEW_EXPENSE"))
            .andExpect(jsonPath("$.expense.description").value("Mercado"))
            .andExpect(jsonPath("$.expense.amount").value("120.50"))
            .andExpect(jsonPath("$.expense.category").value("Alimentación"))
            .andExpect(jsonPath("$.expense.date").value("2026-12-01"))
            .andRespond(withStatus(HttpStatus.ACCEPTED));

        client.sendNewExpense("ana@mail.com", "Ana", "Mercado", new BigDecimal("120.50"), "Alimentación",
            LocalDate.of(2026, 12, 1));

        server.verify();
    }

    @Test
    void aWorkerErrorDoesNotThrow() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        NotificationClient client = new NotificationClient(builder, URL, "s3cret");
        server.expect(requestTo(URL + "/notify")).andRespond(withServerError());

        assertThatCode(() -> client.sendWelcome("ana@mail.com", "Ana")).doesNotThrowAnyException();
        server.verify();
    }

    @Test
    void withoutWorkerUrlNothingIsSent() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        NotificationClient client = new NotificationClient(builder, "", "");

        client.sendWelcome("ana@mail.com", "Ana");

        server.verify(); // no request expected
    }
}
