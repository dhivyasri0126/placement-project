package com.careerpilot.auth;

import com.careerpilot.TestcontainersConfiguration;
import com.careerpilot.auth.entity.Role;
import com.careerpilot.auth.repository.RefreshSessionRepository;
import com.careerpilot.auth.repository.RoleRepository;
import com.careerpilot.company.repository.CompanyRoleRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CompanyRoleRepository companyRoleRepository;

    @Autowired
    private RefreshSessionRepository refreshSessionRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void v4SeedData_PopulatesRolePermissionsAndCompanyRoles() {
        Role student = roleRepository.findByName("STUDENT").orElseThrow();
        Role staff = roleRepository.findByName("STAFF").orElseThrow();
        Role admin = roleRepository.findByName("SUPER_ADMIN").orElseThrow();

        assertThat(student.getPermissions()).isNotEmpty();
        assertThat(staff.getPermissions()).isNotEmpty();
        assertThat(admin.getPermissions()).hasSize(15);
        assertThat(companyRoleRepository.findAll()).isNotEmpty();
    }

    @Test
    void register_LocksRoleToStudent_AndNormalizesEmail_AndRejectsDuplicateWith409() throws Exception {
        String payload = """
                {
                  "name": "Alice Test",
                  "email": "Alice.Test@Example.COM",
                  "password": "Password123",
                  "role": "SUPER_ADMIN"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.email").value("alice.test@example.com"))
                .andExpect(cookie().exists("refreshToken"))
                .andExpect(cookie().httpOnly("refreshToken", true));

        // Duplicate registration with same normalized email -> 409 Conflict
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void refreshToken_CannotBeUsedAsBearerAccessToken_AndReuseRevokesChain() throws Exception {
        String registerPayload = """
                {
                  "name": "Bob Test",
                  "email": "bob.test@example.com",
                  "password": "Password123"
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andReturn();

        Cookie initialCookie = regResult.getResponse().getCookie("refreshToken");
        assertThat(initialCookie).isNotNull();
        String initialRefreshToken = initialCookie.getValue();

        // 1. Refresh token must NOT work as Bearer access token
        mockMvc.perform(get("/api/v1/students/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + initialRefreshToken))
                .andExpect(status().isUnauthorized());

        // 2. Rotate refresh token via /refresh
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(initialCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        Cookie rotatedCookie = refreshResult.getResponse().getCookie("refreshToken");
        assertThat(rotatedCookie).isNotNull();
        assertThat(rotatedCookie.getValue()).isNotEqualTo(initialRefreshToken);

        // 3. Reusing the old (already rotated) refresh token fails with 401 AND revokes the new token too
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(initialCookie))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(rotatedCookie))
                .andExpect(status().isUnauthorized());

        // 4. Verify new access token from valid login works on protected endpoint
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bob.test@example.com\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginJson.get("accessToken").asText();
        Cookie loginCookie = loginResult.getResponse().getCookie("refreshToken");
        assertThat(loginCookie).isNotNull();

        mockMvc.perform(get("/api/v1/students/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk());

        // 5. Logout revokes session
        mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(loginCookie))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(loginCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshAndLogout_RejectDisallowedOriginWith403() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.ORIGIN, "https://evil.example.com"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.ORIGIN, "https://evil.example.com"))
                .andExpect(status().isForbidden());
    }
}
