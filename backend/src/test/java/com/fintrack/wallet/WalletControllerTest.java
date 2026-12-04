package com.fintrack.wallet;

import static com.fintrack.TestData.jwtFor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.common.ApiException;
import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;
import com.fintrack.user.Role;
import com.fintrack.wallet.WalletDtos.WalletDetail;
import com.fintrack.wallet.WalletDtos.WalletSummary;

@WebMvcTest(WalletController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class WalletControllerTest {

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
        when(walletService.unlock(1L, 5L, "walletpass")).thenReturn(new WalletDetail(5L, "Ahorros", new BigDecimal("0.00")));

        mockMvc.perform(post("/api/wallets/5/unlock").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"walletpass\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.balance").value(0.0));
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
