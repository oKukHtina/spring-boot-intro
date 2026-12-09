package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.config.CustomMySqlContainer;
import com.example.entity.User;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class UserRepositoryTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private UserRepository userRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mySqlContainer::getJdbcUrl);
        registry.add("spring.datasource.username", mySqlContainer::getUsername);
        registry.add("spring.datasource.password", mySqlContainer::getPassword);
        registry.add("spring.datasource.driver-class-name",
                mySqlContainer::getDriverClassName);
    }

    @Test
    @DisplayName("Exists by email should return true for existing email")
    void existsByEmail_WithExistingEmail_ShouldReturnTrue() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        userRepository.save(user);

        assertTrue(userRepository.existsByEmail("user@example.com"));
    }

    @Test
    @DisplayName("Exists by email should return false for non-existing email")
    void existsByEmail_WithNonExistingEmail_ShouldReturnFalse() {
        assertFalse(userRepository.existsByEmail("user@example.com"));
    }

    @Test
    @DisplayName("Find by email should return user for existing email")
    void findByEmail_WithExistingEmail_ShouldReturnUser() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        User savedUser = userRepository.save(user);

        Optional<User> actualUser = userRepository.findByEmail("user@example.com");

        assertTrue(actualUser.isPresent());
        assertEquals(savedUser.getId(), actualUser.get().getId());
        assertEquals("user@example.com", actualUser.get().getEmail());
    }

    @Test
    @DisplayName("Find by email should return empty optional for non-existing email")
    void findByEmail_WithNonExistingEmail_ShouldReturnEmptyOptional() {
        Optional<User> actualUser = userRepository.findByEmail("user@example.com");

        assertTrue(actualUser.isEmpty());
    }
}
