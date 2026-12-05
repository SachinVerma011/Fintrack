package com.expensetracker.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {
        "fintrack.security.hardening.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:fintrack_hardening;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.thymeleaf.cache=false"
    }
)
@ActiveProfiles("test")
class ProductionHardeningIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void preventsClickjacking() throws Exception {

        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "X-Frame-Options", "DENY"));
    }

    @Test
    void preventsMimeSniffing() throws Exception {

        mvc.perform(get("/login"))
                .andExpect(header().string(
                        "X-Content-Type-Options", "nosniff"));
    }

    @Test
    void protectsReferrerInformation() throws Exception {

        mvc.perform(get("/login"))
                .andExpect(header().string(
                        "Referrer-Policy", "no-referrer"));
    }

    @Test
    void enablesHstsForHttps() throws Exception {

        mvc.perform(get("/login").secure(true))
                .andExpect(header().exists(
                        "Strict-Transport-Security"));
    }

    @Test
    void enablesReportOnlyCsp() throws Exception {

        mvc.perform(get("/login"))
                .andExpect(header().exists(
                        "Content-Security-Policy-Report-Only"))
                .andExpect(header().doesNotExist(
                        "Content-Security-Policy"));
    }

    @Test
    void limitsLoginRequests() throws Exception {

        for (int i = 0; i < 10; i++) {

            mvc.perform(post("/login")
                    .with(csrf())
                    .with(request -> {
                        request.setRemoteAddr("192.0.2.101");
                        return request;
                    })
                    .param("email", "missing@fintrack.example")
                    .param("password", "InvalidPassword123"))
                    .andExpect(status().is3xxRedirection());
        }

        mvc.perform(post("/login")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr("192.0.2.101");
                    return request;
                }))
                .andExpect(status().is(429))
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void limitsRegistrationRequests() throws Exception {

        for (int i = 0; i < 5; i++) {

            mvc.perform(post("/register")
                    .with(csrf())
                    .with(request -> {
                        request.setRemoteAddr("192.0.2.102");
                        return request;
                    }))
                    .andExpect(status().isOk());
        }

        mvc.perform(post("/register")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr("192.0.2.102");
                    return request;
                }))
                .andExpect(status().is(429));
    }

    @Test
    void limitsApiRequests() throws Exception {

        for (int i = 0; i < 120; i++) {

            mvc.perform(get("/api/v1/expenses")
                    .with(request -> {
                        request.setRemoteAddr("192.0.2.103");
                        return request;
                    }))
                    .andExpect(status().isUnauthorized());
        }

        mvc.perform(get("/api/v1/expenses")
                .with(request -> {
                    request.setRemoteAddr("192.0.2.103");
                    return request;
                }))
                .andExpect(status().is(429))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(header().exists("Retry-After"));
    }
}