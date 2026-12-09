package com.example.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.config.CustomMySqlContainer;
import com.example.dto.request.UserLoginRequestDto;
import com.example.dto.request.UserRegistrationRequestDto;
import com.example.entity.Role;
import com.example.entity.User;
import com.example.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class AuthenticationControllerTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mySqlContainer::getJdbcUrl);
        registry.add("spring.datasource.username", mySqlContainer::getUsername);
        registry.add("spring.datasource.password", mySqlContainer::getPassword);
        registry.add(
                "spring.datasource.driver-class-name",
                mySqlContainer::getDriverClassName
        );
    }

    @Test
    @DisplayName("Register user should create a new user and return HTTP 201")
    void register_WithValidData_ShouldCreateUser() throws Exception {
        UserRegistrationRequestDto requestDto = new UserRegistrationRequestDto();
        requestDto.setEmail("user@example.com");
        requestDto.setPassword("password123");
        requestDto.setRepeatPassword("password123");
        requestDto.setFirstName("Tom");
        requestDto.setLastName("Smith");
        requestDto.setShippingAddress("Kyiv");

        mockMvc.perform(post("/auth/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.firstName").value("Tom"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.shippingAddress").value("Kyiv"));

        User savedUser = userRepository.findByEmail("user@example.com")
                .orElseThrow();

        assertEquals("user@example.com", savedUser.getEmail());
        assertEquals("Tom", savedUser.getFirstName());
        assertEquals("Smith", savedUser.getLastName());

        assertNotEquals("password123", savedUser.getPassword());
        assertTrue(savedUser.getRoles().stream()
                .anyMatch(role -> role.getRoleName() == Role.RoleName.USER));
    }

    @Test
    @DisplayName("Register user with existing email should return HTTP 409")
    void register_WithExistingEmail_ShouldReturnConflict() throws Exception {
        UserRegistrationRequestDto requestDto = new UserRegistrationRequestDto();
        requestDto.setEmail("user@example.com");
        requestDto.setPassword("password123");
        requestDto.setRepeatPassword("password123");
        requestDto.setFirstName("Tom");
        requestDto.setLastName("Smith");

        mockMvc.perform(post("/auth/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Email already exists: " + requestDto.getEmail()));
    }

    @Test
    @DisplayName("Register user with invalid password should return HTTP 400")
    void register_WithInvalidPassword_ShouldReturnBadRequest() throws Exception {
        UserRegistrationRequestDto requestDto = new UserRegistrationRequestDto();
        requestDto.setEmail("user@example.com");
        requestDto.setPassword("123");
        requestDto.setRepeatPassword("123");
        requestDto.setFirstName("Tom");
        requestDto.setLastName("Smith");

        mockMvc.perform(post("/auth/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString(
                                "Password must be at least 8 characters long"
                        )
                ));
    }

    @Test
    @DisplayName("Login with valid credentials should return JWT token")
    void login_WithValidCredentials_ShouldReturnToken() throws Exception {
        UserRegistrationRequestDto registrationDto = new UserRegistrationRequestDto();
        registrationDto.setEmail("user@example.com");
        registrationDto.setPassword("password123");
        registrationDto.setRepeatPassword("password123");
        registrationDto.setFirstName("Tom");
        registrationDto.setLastName("Smith");
        registrationDto.setShippingAddress("Kyiv");

        mockMvc.perform(post("/auth/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registrationDto)))
                .andExpect(status().isCreated());

        UserLoginRequestDto loginDto =
                new UserLoginRequestDto("user@example.com", "password123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    @DisplayName("Login with invalid password should return unauthorized")
    void login_WithInvalidPassword_ShouldReturnUnauthorized() throws Exception {
        UserRegistrationRequestDto registrationDto = new UserRegistrationRequestDto();
        registrationDto.setEmail("user@example.com");
        registrationDto.setPassword("password123");
        registrationDto.setRepeatPassword("password123");
        registrationDto.setFirstName("Tom");
        registrationDto.setLastName("Smith");

        mockMvc.perform(post("/auth/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registrationDto)))
                .andExpect(status().isCreated());

        UserLoginRequestDto loginDto =
                new UserLoginRequestDto("user@example.com", "wrongpass123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"))
                .andExpect(jsonPath("$.path").value("/auth/login"));
    }

    @Test
    @DisplayName("Login with non-existing email should return unauthorized")
    void login_WithNonExistingEmail_ShouldReturnUnauthorized() throws Exception {
        UserLoginRequestDto loginDto =
                new UserLoginRequestDto("user@example.com", "password123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    @DisplayName("Login with blank email should return bad request")
    void login_WithBlankEmail_ShouldReturnBadRequest() throws Exception {
        UserLoginRequestDto loginDto =
                new UserLoginRequestDto("", "password123");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "email: Email cannot be blank"
                ));
    }

    @Test
    @DisplayName("Login with blank password should return bad request")
    void login_WithBlankPassword_ShouldReturnBadRequest() throws Exception {
        UserLoginRequestDto loginDto =
                new UserLoginRequestDto("user@example.com", "");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("Password cannot be blank")
                ));
    }
}
