package com.fintrack.dashboard;

import static com.fintrack.TestData.jwtFor;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;
import com.fintrack.dashboard.DashboardDtos.DashboardResponse;
import com.fintrack.transaction.CategoryTotal;
import com.fintrack.user.Role;

@WebMvcTest(DashboardController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private DashboardService service;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void returnsTheSummaryOfTheTokenUser() throws Exception {
        when(service.summary(7L)).thenReturn(new DashboardResponse(new BigDecimal("5000.00"), new BigDecimal("3200.50"),
            new BigDecimal("1799.50"), List.of(), List.of(new CategoryTotal("Vivienda", new BigDecimal("1500.00")))));

        mockMvc.perform(get("/api/dashboard").with(jwtFor(7L, Role.USER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalIncome").value(5000.0))
            .andExpect(jsonPath("$.totalExpense").value(3200.5))
            .andExpect(jsonPath("$.balance").value(1799.5))
            .andExpect(jsonPath("$.recent").isArray())
            .andExpect(jsonPath("$.expensesByCategory[0].category").value("Vivienda"))
            .andExpect(jsonPath("$.expensesByCategory[0].total").value(1500.0));
    }
}
