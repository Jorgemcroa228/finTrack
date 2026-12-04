package com.fintrack.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.sunny.SunnyController;

@WebMvcTest(SunnyController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class SecurityConfigTest {

    private static final String FRONTEND = "http://localhost:4200";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void allowsCorsFromFrontendOrigin() throws Exception {
        mockMvc.perform(get("/api/sunny").header("Origin", FRONTEND))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND));
    }

    @Test
    void allowsCorsPreflightFromFrontendOrigin() throws Exception {
        mockMvc.perform(options("/api/sunny")
                .header("Origin", FRONTEND)
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "Authorization"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", FRONTEND));
    }

    @Test
    void rejectsCorsFromOtherOrigin() throws Exception {
        mockMvc.perform(get("/api/sunny").header("Origin", "http://evil.com"))
            .andExpect(status().isForbidden())
            .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void protectedRouteWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/private"))
            .andExpect(status().isUnauthorized());
    }
}
