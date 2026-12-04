package com.fintrack.sunny;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;

@WebMvcTest(SunnyController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class SunnyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sunnyReturnsOkStatusWithoutToken() throws Exception {
        mockMvc.perform(get("/api/sunny"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ok"));
    }
}
