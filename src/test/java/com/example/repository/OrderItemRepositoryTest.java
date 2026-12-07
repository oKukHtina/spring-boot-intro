package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.config.CustomMySqlContainer;
import com.example.entity.Book;
import com.example.entity.Order;
import com.example.entity.OrderItem;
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
class OrderItemRepositoryTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mySqlContainer::getJdbcUrl);
        registry.add("spring.datasource.username", mySqlContainer::getUsername);
        registry.add("spring.datasource.password", mySqlContainer::getPassword);
        registry.add("spring.datasource.driver-class-name",
                mySqlContainer::getDriverClassName);
    }

    @Test
    @DisplayName("Find all by order id should return order items")
    void findAllByOrderId_WithExistingOrderItems_ShouldReturnOrderItems() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        User savedUser = userRepository.save(user);

        Order order = new Order();
        order.setUser(savedUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("40.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Ohn");
        book.setIsbn("978-1234567890");
        book.setPrice(new BigDecimal("20.00"));

        Book savedBook = bookRepository.save(book);
        Order savedOrder = orderRepository.save(order);

        OrderItem firstItem = new OrderItem();
        firstItem.setOrder(savedOrder);
        firstItem.setBook(savedBook);
        firstItem.setQuantity(2);
        firstItem.setPrice(new BigDecimal("20.00"));

        orderItemRepository.save(firstItem);

        Page<OrderItem> actualItems = orderItemRepository.findAllByOrderId(
                savedOrder.getId(),
                PageRequest.of(0, 10)
        );

        assertEquals(1, actualItems.getTotalElements());
        assertEquals(savedOrder.getId(), actualItems.getContent().get(0).getOrder().getId());
        assertEquals(2, actualItems.getContent().get(0).getQuantity());
    }

    @Test
    @DisplayName("Find by id and order id should return order item")
    void findByIdAndOrderId_WithExistingOrderItem_ShouldReturnOrderItem() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        User savedUser = userRepository.save(user);

        Order order = new Order();
        order.setUser(savedUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("40.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Smith");
        book.setIsbn("978-1234567891");
        book.setPrice(new BigDecimal("60.00"));

        Book savedBook = bookRepository.save(book);
        Order savedOrder = orderRepository.save(order);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(savedOrder);
        orderItem.setBook(savedBook);
        orderItem.setQuantity(2);
        orderItem.setPrice(new BigDecimal("20.00"));

        OrderItem savedOrderItem = orderItemRepository.save(orderItem);

        Optional<OrderItem> actualOrderItem =
                orderItemRepository.findByIdAndOrderId(
                        savedOrderItem.getId(),
                        savedOrder.getId()
                );

        assertTrue(actualOrderItem.isPresent());
        assertEquals(savedOrderItem.getId(), actualOrderItem.get().getId());
        assertEquals(savedOrder.getId(), actualOrderItem.get().getOrder().getId());
    }

    @Test
    @DisplayName("Find by id and order id should return empty for another order")
    void findByIdAndOrderId_WithAnotherOrderId_ShouldReturnEmpty() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        User savedUser = userRepository.save(user);

        Order firstOrder = new Order();
        firstOrder.setUser(savedUser);
        firstOrder.setStatus(Order.Status.PENDING);
        firstOrder.setTotal(new BigDecimal("20.00"));
        firstOrder.setOrderDate(LocalDateTime.now());
        firstOrder.setShippingAddress("Main Street 10");

        Order secondOrder = new Order();
        secondOrder.setUser(savedUser);
        secondOrder.setStatus(Order.Status.PENDING);
        secondOrder.setTotal(new BigDecimal("20.00"));
        secondOrder.setOrderDate(LocalDateTime.now());
        secondOrder.setShippingAddress("Second Street 20");

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Ohn");
        book.setIsbn("978-1234567892");
        book.setPrice(new BigDecimal("20.00"));

        Book savedBook = bookRepository.save(book);
        Order savedFirstOrder = orderRepository.save(firstOrder);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(savedFirstOrder);
        orderItem.setBook(savedBook);
        orderItem.setQuantity(1);
        orderItem.setPrice(new BigDecimal("20.00"));

        OrderItem savedOrderItem = orderItemRepository.save(orderItem);
        Order savedSecondOrder = orderRepository.save(secondOrder);

        Optional<OrderItem> actualOrderItem =
                orderItemRepository.findByIdAndOrderId(
                        savedOrderItem.getId(),
                        savedSecondOrder.getId()
                );

        assertTrue(actualOrderItem.isEmpty());
    }
}
