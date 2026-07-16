package com.example.api;

import com.example.dto.ProfilDto;
import com.example.service.ProfilService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProfilService profilService;

    @Test
    void profileCreationRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Public\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validProfileReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/v1/profiles")
                        .with(httpBasic("ali", "password123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"API Test\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("API Test"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void invalidProfileReturnsStructuredBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.violations.name").exists());
    }

    @Test
    @WithMockUser(username = "ali", roles = "USER")
    void userCannotReadAnotherWallet() throws Exception {
        mockMvc.perform(get("/api/v1/economy/ShadowWolf0"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @WithMockUser(username = "ali", roles = "USER")
    void communityAuthorComesFromAuthenticatedUser() throws Exception {
        mockMvc.perform(post("/api/v1/community/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Publication de test\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("ali"));
    }
}
