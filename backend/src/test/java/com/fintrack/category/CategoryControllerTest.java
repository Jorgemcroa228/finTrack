package com.fintrack.category;

import static com.fintrack.TestData.category;
import static com.fintrack.TestData.jwtFor;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;
import com.fintrack.user.Role;

@WebMvcTest(CategoryController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CategoryRepository categories;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/categories")).andExpect(status().isUnauthorized());
    }

    @Test
    void listsCategoriesOfOneType() throws Exception {
        when(categories.findByTypeOrderByIdAsc(TransactionType.INCOME))
            .thenReturn(List.of(category(1, "Salario", TransactionType.INCOME), category(2, "Negocios", TransactionType.INCOME)));

        mockMvc.perform(get("/api/categories").param("type", "INCOME").with(jwtFor(1L, Role.USER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].name").value("Salario"))
            .andExpect(jsonPath("$[0].type").value("INCOME"));
    }

    @Test
    void listsAllCategoriesWithoutType() throws Exception {
        when(categories.findAllByOrderByIdAsc()).thenReturn(List.of(category(1, "Salario", TransactionType.INCOME),
            category(4, "Alimentación", TransactionType.EXPENSE)));

        mockMvc.perform(get("/api/categories").with(jwtFor(1L, Role.USER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void invalidTypeReturns400() throws Exception {
        mockMvc.perform(get("/api/categories").param("type", "OTHER").with(jwtFor(1L, Role.USER)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("type: valor inválido"));
    }
}
