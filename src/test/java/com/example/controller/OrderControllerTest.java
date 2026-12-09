package com.example.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.config.CustomMySqlContainer;
import com.example.dto.request.OrderRequestDto;
import com.example.dto.request.StatusRequestDto;
import com.example.entity.Book;
import com.example.entity.CartItem;
import com.example.entity.Order;
import com.example.entity.OrderItem;
import com.example.entity.Role;
import com.example.entity.ShoppingCart;
import com.example.entity.User;
import com.example.repository.BookRepository;
import com.example.repository.CartItemRepository;
import com.example.repository.OrderItemRepository;
import com.example.repository.OrderRepository;
import com.example.repository.RoleRepository;
import com.example.repository.ShoppingCartRepository;
import com.example.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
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
class OrderControllerTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShoppingCartRepository shoppingCartRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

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
    @DisplayName("Create order should return the created order with HTTP 201")
    void addOrder_ShouldReturnCreatedOrder() throws Exception {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        Role savedRole = roleRepository.findByRoleName(Role.RoleName.USER)
                .orElseThrow();

        user.setRoles(Set.of(savedRole));
        User savedUser = userRepository.save(user);

        ShoppingCart cart = new ShoppingCart();
        cart.setUser(savedUser);

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Ohn");
        book.setIsbn("978-1234567890");
        book.setPrice(new BigDecimal("20.00"));

        Book savedBook = bookRepository.save(book);
        ShoppingCart savedCart = shoppingCartRepository.save(cart);

        CartItem cartItem = new CartItem();
        cartItem.setShoppingCart(savedCart);
        cartItem.setBook(savedBook);
        cartItem.setQuantity(2);
        savedCart.getCartItems().add(cartItem);

        cartItemRepository.save(cartItem);

        OrderRequestDto requestDto = new OrderRequestDto("Main Street 10");

        mockMvc.perform(post("/orders")
                        .with(user(savedUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.total").value(40.00));

        List<Order> orders = orderRepository.findAll();

        assertEquals(1, orders.size());
        assertEquals(savedUser.getId(), orders.get(0).getUser().getId());

        ShoppingCart updatedCart = shoppingCartRepository.findById(savedCart.getId())
                .orElseThrow();

        assertTrue(updatedCart.getCartItems().isEmpty());
    }

    @Test
    @DisplayName("Get order history should return only current user's orders")
    void getOrderHistory_ShouldReturnCurrentUserOrders() throws Exception {
        User firstUser = new User();
        firstUser.setEmail("user1@example.com");
        firstUser.setPassword("password123");
        firstUser.setFirstName("Tom");
        firstUser.setLastName("Smith");

        Role savedRole = roleRepository.findByRoleName(Role.RoleName.USER)
                .orElseThrow();
        firstUser.setRoles(Set.of(savedRole));

        User secondUser = new User();
        secondUser.setEmail("user2@example.com");
        secondUser.setPassword("password123");
        secondUser.setFirstName("John");
        secondUser.setLastName("Brown");
        secondUser.setRoles(Set.of(savedRole));

        User savedFirstUser = userRepository.save(firstUser);

        Order firstOrder = new Order();
        firstOrder.setUser(savedFirstUser);
        firstOrder.setStatus(Order.Status.PENDING);
        firstOrder.setTotal(new BigDecimal("40.00"));
        firstOrder.setOrderDate(LocalDateTime.now());
        firstOrder.setShippingAddress("Main Street 10");

        User savedSecondUser = userRepository.save(secondUser);

        Order secondOrder = new Order();
        secondOrder.setUser(savedSecondUser);
        secondOrder.setStatus(Order.Status.PENDING);
        secondOrder.setTotal(new BigDecimal("60.00"));
        secondOrder.setOrderDate(LocalDateTime.now());
        secondOrder.setShippingAddress("Green Street 5");

        orderRepository.save(secondOrder);
        Order savedFirstOrder = orderRepository.save(firstOrder);

        mockMvc.perform(get("/orders")
                        .with(user(savedFirstUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(savedFirstOrder.getId()))
                .andExpect(jsonPath("$.content[0].userId").value(savedFirstUser.getId()))
                .andExpect(jsonPath("$.content[0].status").value("PENDING"))
                .andExpect(jsonPath("$.content[0].total").value(40.00));
    }

    @Test
    @DisplayName("Update order status should change order status")
    void updateOrderStatus_ShouldUpdateOrderStatus() throws Exception {
        Role savedRole = roleRepository.findByRoleName(Role.RoleName.ADMIN)
                .orElseThrow();

        User admin = new User();
        admin.setEmail("admin23@example.com");
        admin.setPassword("password123");
        admin.setFirstName("Admin");
        admin.setLastName("Smith");
        admin.setRoles(Set.of(savedRole));

        Role userRole = roleRepository.findByRoleName(Role.RoleName.USER)
                .orElseThrow();

        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");
        user.setRoles(Set.of(userRole));

        User savedUser = userRepository.save(user);

        Order order = new Order();
        order.setUser(savedUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("40.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        Order savedOrder = orderRepository.save(order);

        StatusRequestDto requestDto = new StatusRequestDto(Order.Status.DELIVERED);
        User savedAdmin = userRepository.save(admin);

        mockMvc.perform(patch("/orders/{id}", savedOrder.getId())
                        .with(user(savedAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedOrder.getId()))
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        Order updatedOrder = orderRepository.findById(savedOrder.getId())
                .orElseThrow();

        assertEquals(Order.Status.DELIVERED, updatedOrder.getStatus());
    }

    @Test
    @DisplayName("Get all order items should return items of current user's order")
    void getAllOrderItems_ShouldReturnOrderItems() throws Exception {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        Role savedRole = roleRepository.findByRoleName(Role.RoleName.USER)
                .orElseThrow();
        user.setRoles(Set.of(savedRole));

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Ohn");
        book.setIsbn("978-1234567890");
        book.setPrice(new BigDecimal("20.00"));

        User savedUser = userRepository.save(user);

        Order order = new Order();
        order.setUser(savedUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("40.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        Order savedOrder = orderRepository.save(order);
        Book savedBook = bookRepository.save(book);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(savedOrder);
        orderItem.setBook(savedBook);
        orderItem.setQuantity(2);
        orderItem.setPrice(new BigDecimal("20.00"));

        OrderItem savedOrderItem = orderItemRepository.save(orderItem);

        mockMvc.perform(get("/orders/{id}/items", savedOrder.getId())
                        .with(user(savedUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(savedOrderItem.getId()))
                .andExpect(jsonPath("$.content[0].quantity").value(2));
    }

    @Test
    @DisplayName("Get order item should return the requested order item")
    void getOrderItem_ShouldReturnOrderItem() throws Exception {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password123");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        Role savedRole = roleRepository.findByRoleName(Role.RoleName.USER)
                .orElseThrow();
        user.setRoles(Set.of(savedRole));

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Ohn");
        book.setIsbn("978-1234567890");
        book.setPrice(new BigDecimal("20.00"));

        User savedUser = userRepository.save(user);

        Order order = new Order();
        order.setUser(savedUser);
        order.setStatus(Order.Status.PENDING);
        order.setTotal(new BigDecimal("40.00"));
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress("Main Street 10");

        Order savedOrder = orderRepository.save(order);
        Book savedBook = bookRepository.save(book);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(savedOrder);
        orderItem.setBook(savedBook);
        orderItem.setQuantity(2);
        orderItem.setPrice(new BigDecimal("20.00"));

        OrderItem savedOrderItem = orderItemRepository.save(orderItem);

        mockMvc.perform(get("/orders/{orderId}/items/{orderItemId}",
                        savedOrder.getId(), savedOrderItem.getId())
                        .with(user(savedUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedOrderItem.getId()))
                .andExpect(jsonPath("$.quantity").value(2));
    }
}
