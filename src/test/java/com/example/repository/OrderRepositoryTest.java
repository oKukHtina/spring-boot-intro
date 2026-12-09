package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.config.CustomMySqlContainer;
import com.example.entity.Order;
import com.example.entity.User;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class OrderRepositoryTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private OrderRepository orderRepository;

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
    @DisplayName("Find all by user id should return user's orders")
    void findAllByUserId_WithExistingOrders_ShouldReturnOrders() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        User savedUser = userRepository.save(user);

        Order order = new Order();
        order.setUser(savedUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("100.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        orderRepository.save(order);

        Page<Order> actualOrders = orderRepository.findAllByUserId(
                savedUser.getId(),
                PageRequest.of(0, 10)
        );

        assertEquals(1, actualOrders.getTotalElements());
        assertEquals(savedUser.getId(), actualOrders.getContent().get(0).getUser().getId());
    }

    @Test
    @DisplayName("Find by id and user id should return order")
    void findByIdAndUserId_WithExistingOrderAndUser_ShouldReturnOrder() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        User savedUser = userRepository.save(user);

        Order order = new Order();
        order.setUser(savedUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("100.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        Order savedOrder = orderRepository.save(order);

        Optional<Order> actualOrder = orderRepository.findByIdAndUserId(
                savedOrder.getId(),
                savedUser.getId()
        );

        assertTrue(actualOrder.isPresent());
        assertEquals(savedOrder.getId(), actualOrder.get().getId());
    }

    @Test
    @DisplayName("Find by id and user id should return empty for another user")
    void findByIdAndUserId_WithAnotherUserId_ShouldReturnEmpty() {
        User firstUser = new User();
        firstUser.setEmail("first@example.com");
        firstUser.setPassword("password123");
        firstUser.setFirstName("Tom");
        firstUser.setLastName("Smith");

        User secondUser = new User();
        secondUser.setEmail("second@example.com");
        secondUser.setPassword("password123");
        secondUser.setFirstName("John");
        secondUser.setLastName("Doe");

        User savedSecondUser = userRepository.save(secondUser);
        User savedFirstUser = userRepository.save(firstUser);

        Order order = new Order();
        order.setUser(savedFirstUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("100.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        Order savedOrder = orderRepository.save(order);

        Optional<Order> actualOrder = orderRepository.findByIdAndUserId(
                savedOrder.getId(),
                savedSecondUser.getId()
        );

        assertTrue(actualOrder.isEmpty());
    }
}
