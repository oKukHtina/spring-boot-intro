package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.config.CustomMySqlContainer;
import com.example.entity.Role;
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
class RoleRepositoryTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private RoleRepository roleRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mySqlContainer::getJdbcUrl);
        registry.add("spring.datasource.username", mySqlContainer::getUsername);
        registry.add("spring.datasource.password", mySqlContainer::getPassword);
        registry.add("spring.datasource.driver-class-name",
                mySqlContainer::getDriverClassName);
    }

    @Test
    @DisplayName("Find by role name should return USER role")
    void findByRoleName_WithExistingRole_ShouldReturnRole() {
        Optional<Role> actualRole = roleRepository.findByRoleName(Role.RoleName.USER);

        assertTrue(actualRole.isPresent());
        assertEquals(Role.RoleName.USER, actualRole.get().getRoleName());
    }

    @Test
    @DisplayName("Find by role name should return ADMIN role")
    void findByRoleName_WithAdminRole_ShouldReturnRole() {
        Optional<Role> actualRole = roleRepository.findByRoleName(Role.RoleName.ADMIN);

        assertTrue(actualRole.isPresent());
        assertEquals(Role.RoleName.ADMIN, actualRole.get().getRoleName());
    }
}
