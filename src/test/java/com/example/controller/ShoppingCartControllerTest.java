package com.example.controller;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.config.CustomMySqlContainer;
import com.example.dto.request.CartItemRequestDto;
import com.example.dto.request.QuantityCartItemRequestDto;
import com.example.entity.Book;
import com.example.entity.CartItem;
import com.example.entity.Role;
import com.example.entity.ShoppingCart;
import com.example.entity.User;
import com.example.repository.BookRepository;
import com.example.repository.CartItemRepository;
import com.example.repository.RoleRepository;
import com.example.repository.ShoppingCartRepository;
import com.example.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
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
class ShoppingCartControllerTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ShoppingCartRepository shoppingCartRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    private User user;

    private ShoppingCart shoppingCart;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password");
        user.setFirstName("Tom");
        user.setLastName("Smith");

        Role savedRole = roleRepository.findByRoleName(Role.RoleName.USER)
                .orElseThrow();

        user.setRoles(Set.of(savedRole));

        user = userRepository.save(user);

        shoppingCart = new ShoppingCart();
        shoppingCart.setUser(user);
        shoppingCart = shoppingCartRepository.save(shoppingCart);
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mySqlContainer::getJdbcUrl);
        registry.add("spring.datasource.username", mySqlContainer::getUsername);
        registry.add("spring.datasource.password", mySqlContainer::getPassword);
        registry.add("spring.datasource.driver-class-name",
                mySqlContainer::getDriverClassName);
    }

    @Test
    @DisplayName("Create cart item should add book to shopping cart")
    void createCartItem_ShouldAddBookToShoppingCart() throws Exception {
        Book book = createBook();

        CartItemRequestDto requestDto = new CartItemRequestDto(
                book.getId(),
                2
        );

        mockMvc.perform(post("/cart")
                        .with(user(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(shoppingCart.getId()))
                .andExpect(jsonPath("$.userId").value(user.getId()))
                .andExpect(jsonPath("$.cartItems.length()").value(1))
                .andExpect(jsonPath("$.cartItems[0].bookId").value(book.getId()))
                .andExpect(jsonPath("$.cartItems[0].bookTitle").value("NeverLand1"))
                .andExpect(jsonPath("$.cartItems[0].quantity").value(2));
    }

    @Test
    @DisplayName("Get shopping cart should return user's shopping cart")
    void getShoppingCart_ShouldReturnShoppingCart() throws Exception {
        mockMvc.perform(get("/cart")
                        .with(user(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shoppingCart.getId()))
                .andExpect(jsonPath("$.userId").value(user.getId()))
                .andExpect(jsonPath("$.cartItems.length()").value(0));
    }

    @Test
    @DisplayName("Update cart item should change its quantity")
    void updateCartItem_ShouldUpdateQuantity() throws Exception {
        Book book = createBook();

        CartItem cartItem = new CartItem();
        cartItem.setShoppingCart(shoppingCart);
        cartItem.setBook(book);
        cartItem.setQuantity(2);
        shoppingCart.getCartItems().add(cartItem);

        cartItem = cartItemRepository.save(cartItem);

        QuantityCartItemRequestDto requestDto =
                new QuantityCartItemRequestDto(5);

        mockMvc.perform(put("/cart/items/{id}", cartItem.getId())
                        .with(user(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shoppingCart.getId()))
                .andExpect(jsonPath("$.cartItems.length()").value(1))
                .andExpect(jsonPath("$.cartItems[0].bookId").value(book.getId()))
                .andExpect(jsonPath("$.cartItems[0].quantity").value(5));
    }

    @Test
    @DisplayName("Delete cart item should remove it from shopping cart")
    void deleteCartItem_ShouldRemoveCartItem() throws Exception {
        Book book = createBook();

        CartItem cartItem = new CartItem();
        cartItem.setShoppingCart(shoppingCart);
        cartItem.setBook(book);
        cartItem.setQuantity(2);

        shoppingCart.getCartItems().add(cartItem);
        cartItem = cartItemRepository.save(cartItem);

        mockMvc.perform(delete("/cart/items/{id}", cartItem.getId())
                        .with(user(user)))
                .andExpect(status().isNoContent());

        assertTrue(
                cartItemRepository.findById(cartItem.getId()).isEmpty()
        );
    }

    private Book createBook() {
        Book book = new Book();
        book.setTitle("NeverLand1");
        book.setAuthor("John Ohn");
        book.setIsbn("168-1684967880");
        book.setPrice(new BigDecimal("60.00"));
        book.setCoverImage("https://example.com/book-cover.jpg");
        book.setDescription("magic magic magic");

        return bookRepository.save(book);
    }
}
