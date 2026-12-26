package com.krikbuzz.live;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.LoginRequest;
import com.krikbuzz.live.dto.SignupRequest;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static java.util.Objects.requireNonNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:krikbuzz_auth_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.simulation.scheduler-enabled=false",
        "app.jwt.secret=test-secret-key-that-is-at-least-thirty-two-bytes"
})
@AutoConfigureMockMvc
class AuthApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void clearUsers() {
        userRepository.deleteAll();
    }

    @Test
    void signupCreatesFanAndReturnsTokenAndUser() throws Exception {
        SignupRequest request = new SignupRequest("Fan@Example.com", "CricketFan", "strong-pass-123");

        mockMvc.perform(post("/api/auth/signup")
                .contentType("application/json")
                .content(toJson(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andExpect(jsonPath("$.user.id").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("fan@example.com"))
                .andExpect(jsonPath("$.user.username").value("cricketfan"))
                .andExpect(jsonPath("$.user.role").value("FAN"));

        User user = userRepository.findByEmailIgnoreCase("fan@example.com").orElseThrow();
        assertTrue(passwordEncoder.matches("strong-pass-123", user.getPasswordHash()));
        assertEquals(Role.FAN, user.getRole());
    }

    @Test
    void contractSignupAcceptsNameAndReturnsTokenAlias() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                .contentType("application/json")
                .content("""
                        {"email":"contract@example.com","password":"strong-pass-123","name":"Contract Fan"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.name").value("contract fan"))
                .andExpect(jsonPath("$.user.username").value("contract fan"));
    }

    @Test
    void loginReturnsTokenAndRejectsInvalidPassword() throws Exception {
        SignupRequest signup = new SignupRequest("login@example.com", "loginfan", "strong-pass-123");
        mockMvc.perform(post("/api/auth/signup")
                .contentType("application/json")
                .content(toJson(signup)))
                .andExpect(status().isCreated());

        LoginRequest validLogin = new LoginRequest("LOGIN@example.com", "strong-pass-123");
        mockMvc.perform(post("/api/auth/login")
                .contentType("application/json")
                .content(toJson(validLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("FAN"));

        LoginRequest invalidLogin = new LoginRequest("login@example.com", "wrong-password");
        mockMvc.perform(post("/api/auth/login")
                .contentType("application/json")
                .content(toJson(invalidLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void signupRejectsDuplicateEmail() throws Exception {
        SignupRequest first = new SignupRequest("duplicate@example.com", "firstfan", "strong-pass-123");
        mockMvc.perform(post("/api/auth/signup")
                .contentType("application/json")
                .content(toJson(first)))
                .andExpect(status().isCreated());

        SignupRequest duplicate = new SignupRequest("DUPLICATE@example.com", "secondfan", "strong-pass-123");
        mockMvc.perform(post("/api/auth/signup")
                .contentType("application/json")
                .content(toJson(duplicate)))
                .andExpect(status().isConflict());
    }

    @Test
    void privateApiRequiresAuthenticationAndAdminApiRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/private/resource"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/private/resource")
                .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());

        User fan = userRepository.saveAndFlush(new User(
                "fan@example.com", "fanuser", passwordEncoder.encode("strong-pass-123"), Role.FAN));
        String fanToken = jwtService.generateToken(fan.getId(), fan.getRole());

        mockMvc.perform(get("/api/private/resource")
                .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/admin/resource")
                .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isForbidden());

        User admin = userRepository.saveAndFlush(new User(
                "admin@example.com", "adminuser", passwordEncoder.encode("strong-pass-123"), Role.ADMIN));
        String adminToken = jwtService.generateToken(admin.getId(), admin.getRole());
        mockMvc.perform(get("/api/admin/resource")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @NonNull
    private String toJson(@NonNull Object value) throws JsonProcessingException {
        return requireNonNull(objectMapper.writeValueAsString(value));
    }
}
