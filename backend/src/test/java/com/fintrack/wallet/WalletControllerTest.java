package com.fintrack.wallet;

import static com.fintrack.TestData.jwtFor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import com.fintrack.transaction.TransactionDtos.WalletRef;
import com.fintrack.user.Role;
import com.fintrack.wallet.WalletDtos.WalletDetail;
import com.fintrack.wallet.WalletDtos.WalletMovementRequest;
import com.fintrack.wallet.WalletDtos.WalletMovementResponse;
import com.fintrack.wallet.WalletDtos.WalletSummary;

@WebMvcTest(WalletController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class WalletControllerTest {

    private static final TransactionResponse EXPENSE = new TransactionResponse(10L, "Mercado",
        new BigDecimal("120000.00"), TransactionType.EXPENSE, LocalDate.of(2026, 12, 1),
        new CategoryRef(4L, "Alimentación"), new WalletRef(5L, "Ahorros"));
    private static final WalletDetail DETAIL = new WalletDetail(5L, "Ahorros", new BigDecimal("380000.00"),
        List.of(EXPENSE), 2);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private WalletService walletService;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/wallets")).andExpect(status().isUnauthorized());
    }

    @Test
    void listDoesNotIncludeBalance() throws Exception {
        when(walletService.list(1L)).thenReturn(List.of(new WalletSummary(5L, "Ahorros")));

        mockMvc.perform(get("/api/wallets").with(jwtFor(1L, Role.USER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Ahorros"))
            .andExpect(jsonPath("$[0].balance").doesNotExist());
    }

    @Test
    void createReturns201() throws Exception {
        when(walletService.create(eq(1L), any())).thenReturn(new WalletSummary(5L, "Ahorros"));

        mockMvc.perform(post("/api/wallets").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ahorros\",\"password\":\"walletpass\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void createWithRepeatedNameReturns409() throws Exception {
        when(walletService.create(eq(1L), any())).thenThrow(ApiException.conflict("Ya tienes una billetera con ese nombre"));

        mockMvc.perform(post("/api/wallets").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ahorros\",\"password\":\"walletpass\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void unlockReturnsBalance() throws Exception {
        when(walletService.unlock(1L, 5L, "walletpass")).thenReturn(DETAIL);

        mockMvc.perform(post("/api/wallets/5/unlock").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"walletpass\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.balance").value(380000.0))
            .andExpect(jsonPath("$.movements[0].description").value("Mercado"))
            .andExpect(jsonPath("$.movements[0].wallet.name").value("Ahorros"))
            .andExpect(jsonPath("$.totalMovements").value(2));
    }

    // ---- Movements (spec 011) ----

    private static final String MOVEMENT = """
        {"password":"walletpass","type":"EXPENSE","description":"Mercado","amount":120000,
         "date":"2026-12-01","categoryId":4}
        """;

    @Test
    void addMovementReturns201WithTheNewBalanceAndHistory() throws Exception {
        when(walletService.addMovement(eq(1L), eq(5L), any())).thenReturn(new WalletMovementResponse(DETAIL, EXPENSE));

        mockMvc.perform(post("/api/wallets/5/movements").with(jwtFor(1L, Role.USER))
                .contentType(MediaType.APPLICATION_JSON).content(MOVEMENT))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.wallet.balance").value(380000.0))
            .andExpect(jsonPath("$.wallet.movements[0].id").value(10))
            .andExpect(jsonPath("$.transaction.type").value("EXPENSE"));

        ArgumentCaptor<WalletMovementRequest> sent = ArgumentCaptor.forClass(WalletMovementRequest.class);
        verify(walletService).addMovement(eq(1L), eq(5L), sent.capture());
        assertThat(sent.getValue().password()).isEqualTo("walletpass");
        assertThat(sent.getValue().amount()).isEqualByComparingTo("120000");
    }

    @Test
    void addMovementValidatesTheBody() throws Exception {
        for (String body : new String[] {
                "{\"type\":\"EXPENSE\",\"description\":\"x\",\"amount\":1,\"date\":\"2026-12-01\",\"categoryId\":4}",
                "{\"password\":\"p\",\"type\":\"EXPENSE\",\"description\":\"x\",\"amount\":0,\"date\":\"2026-12-01\",\"categoryId\":4}",
                "{\"password\":\"p\",\"type\":\"EXPENSE\",\"description\":\"x\",\"amount\":1,\"date\":\"2999-01-01\",\"categoryId\":4}",
                "{\"password\":\"p\",\"type\":\"EXPENSE\",\"description\":\"\",\"amount\":1,\"date\":\"2026-12-01\",\"categoryId\":4}" }) {
            mockMvc.perform(post("/api/wallets/5/movements").with(jwtFor(1L, Role.USER))
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        }
        verify(walletService, never()).addMovement(any(), any(), any());
    }

    @Test
    void insufficientBalanceReturns400WithTheMessage() throws Exception {
        when(walletService.addMovement(eq(1L), eq(5L), any()))
            .thenThrow(ApiException.badRequest("Saldo insuficiente en la billetera"));

        mockMvc.perform(post("/api/wallets/5/movements").with(jwtFor(1L, Role.USER))
                .contentType(MediaType.APPLICATION_JSON).content(MOVEMENT))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Saldo insuficiente en la billetera"));
    }

    @Test
    void addMovementWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/wallets/5/movements").contentType(MediaType.APPLICATION_JSON).content(MOVEMENT))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void unlockWithWrongPasswordReturns403() throws Exception {
        when(walletService.unlock(1L, 5L, "wrong-pass")).thenThrow(ApiException.forbidden("Contraseña de la billetera incorrecta"));

        mockMvc.perform(post("/api/wallets/5/unlock").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"wrong-pass\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void unlockWalletOfAnotherUserReturns404() throws Exception {
        when(walletService.unlock(2L, 5L, "walletpass")).thenThrow(ApiException.notFound("Billetera no encontrada"));

        mockMvc.perform(post("/api/wallets/5/unlock").with(jwtFor(2L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"walletpass\"}"))
            .andExpect(status().isNotFound());
    }
}
