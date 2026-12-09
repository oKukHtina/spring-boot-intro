package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.config.CustomMySqlContainer;
import com.example.entity.ShoppingCart;
import com.example.entity.User;
import java.util.Optional;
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
class ShoppingCartRepositoryTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private ShoppingCartRepository shoppingCartRepository;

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
    void findByUserId_WithExistingUserId_ShouldReturnShoppingCart() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password");
        user.setFirstName("John");
        user.setLastName("Do");

        User savedUser = userRepository.save(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setUser(savedUser);

        shoppingCartRepository.save(shoppingCart);

        Optional<ShoppingCart> result = shoppingCartRepository.findByUserId(savedUser.getId());

        assertTrue(result.isPresent());
        assertNotNull(result.get());
        assertEquals(savedUser.getId(), result.get().getId());
        assertEquals(savedUser.getId(), result.get().getUser().getId());
    }

    @Test
    void findByUserId_WithNonExistingCart_ShouldReturnEmptyOptional() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password");
        user.setFirstName("Jane");
        user.setLastName("Do");

        User savedUser = userRepository.save(user);

        Optional<ShoppingCart> result = shoppingCartRepository.findByUserId(savedUser.getId());

        assertTrue(result.isEmpty());
    }
}
