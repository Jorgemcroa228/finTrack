package com.fintrack.transaction;

import static com.fintrack.TestData.jwtFor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.category.TransactionType;
import com.fintrack.common.ApiException;
import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;
import com.fintrack.transaction.TransactionDtos.CategoryRef;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;
import com.fintrack.user.Role;

@WebMvcTest(TransactionController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class TransactionControllerTest {

    private static final String BODY = """
        {"type":"EXPENSE","description":"Mercado","amount":120.5,"date":"2026-12-01","categoryId":4}
        """;
    private static final TransactionResponse RESPONSE = new TransactionResponse(3L, "Mercado", new BigDecimal("120.50"),
        TransactionType.EXPENSE, LocalDate.of(2026, 12, 1), new CategoryRef(4L, "Alimentación"), null);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private TransactionService service;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/transactions").param("type", "EXPENSE")).andExpect(status().isUnauthorized());
    }

    @Test
    void listReturnsTheTransactionsOfTheTokenUser() throws Exception {
        when(service.list(7L, TransactionType.EXPENSE, LocalDate.of(2026, 12, 1), null)).thenReturn(List.of(RESPONSE));

        mockMvc.perform(get("/api/transactions").param("type", "EXPENSE").param("from", "2026-12-01")
                .with(jwtFor(7L, Role.USER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].description").value("Mercado"))
            .andExpect(jsonPath("$[0].amount").value(120.5))
            .andExpect(jsonPath("$[0].date").value("2026-12-01"))
            .andExpect(jsonPath("$[0].category.name").value("Alimentación"));
    }

    @Test
    void listWithoutTypeReturns400() throws Exception {
        mockMvc.perform(get("/api/transactions").with(jwtFor(7L, Role.USER)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("type: es obligatorio"));
    }

    @Test
    void createReturns201() throws Exception {
        when(service.create(eq(7L), any())).thenReturn(RESPONSE);

        mockMvc.perform(post("/api/transactions").with(jwtFor(7L, Role.USER))
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(3));
    }

    @Test
    void invalidAmountsReturn400() throws Exception {
        for (String amount : new String[] { "0", "-5", "10.555" }) {
            mockMvc.perform(post("/api/transactions").with(jwtFor(7L, Role.USER))
                    .contentType(MediaType.APPLICATION_JSON).content(BODY.replace("120.5", amount)))
                .andExpect(status().isBadRequest());
        }
        verify(service, never()).create(any(), any());
    }

    @Test
    void futureDateReturns400() throws Exception {
        String future = LocalDate.now().plusDays(2).toString();
        mockMvc.perform(post("/api/transactions").with(jwtFor(7L, Role.USER))
                .contentType(MediaType.APPLICATION_JSON).content(BODY.replace("2026-12-01", future)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void blankDescriptionReturns400() throws Exception {
        mockMvc.perform(post("/api/transactions").with(jwtFor(7L, Role.USER))
                .contentType(MediaType.APPLICATION_JSON).content(BODY.replace("Mercado", " ")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateReturns200() throws Exception {
        when(service.update(eq(7L), eq(3L), any())).thenReturn(RESPONSE);

        mockMvc.perform(put("/api/transactions/3").with(jwtFor(7L, Role.USER))
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isOk());
    }

    @Test
    void transactionOfAnotherUserReturns404() throws Exception {
        when(service.update(eq(8L), eq(3L), any())).thenThrow(ApiException.notFound("Movimiento no encontrado"));
        doThrow(ApiException.notFound("Movimiento no encontrado")).when(service).delete(8L, 3L);

        mockMvc.perform(put("/api/transactions/3").with(jwtFor(8L, Role.USER))
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/transactions/3").with(jwtFor(8L, Role.USER)))
            .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/transactions/3").with(jwtFor(7L, Role.USER)))
            .andExpect(status().isNoContent());
        verify(service).delete(7L, 3L);
    }
}
