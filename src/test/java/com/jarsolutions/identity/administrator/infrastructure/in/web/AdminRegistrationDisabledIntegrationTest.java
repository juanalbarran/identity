package com.jarsolutions.identity.administrator.infrastructure.in.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.jarsolutions.identity.IntegrationTest;

@IntegrationTest
@TestPropertySource(properties = "identity.admin.registration-enabled=false")
class AdminRegistrationDisabledIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void registrationAnswersNotFound() throws Exception {
        mvc.perform(get("/admin/register")).andExpect(status().isNotFound());
        mvc.perform(post("/admin/register").with(csrf())
                        .param("tenantName", "Acme").param("username", "ana").param("email", "a@example.com")
                        .param("password", "a long enough password")
                        .param("passwordConfirmation", "a long enough password"))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginPageDoesNotLinkToRegistration() throws Exception {
        mvc.perform(get("/admin/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.not(Matchers.containsString("/admin/register"))));
    }
}
