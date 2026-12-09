package com.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.config.CustomMySqlContainer;
import com.example.entity.Book;
import com.example.entity.CartItem;
import com.example.entity.ShoppingCart;
import com.example.entity.User;
import java.math.BigDecimal;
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
class CartItemRepositoryTest {
    @Container
    private static CustomMySqlContainer mySqlContainer =
            CustomMySqlContainer.getInstance();

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private ShoppingCartRepository shoppingCartRepository;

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
    void findByShoppingCartIdAndBookId_WithExistingCartItem_ShouldReturnCartItem() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password");
        user.setFirstName("John");
        user.setLastName("Do");

        User savedUser = userRepository.save(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setUser(savedUser);

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Smith");
        book.setIsbn("168-1684967881");
        book.setPrice(BigDecimal.valueOf(60));
        book.setCoverImage("https://example.com/book.jpg");
        book.setDescription("magic magic magic");

        Book savedBook = bookRepository.save(book);
        ShoppingCart savedCart = shoppingCartRepository.save(shoppingCart);

        CartItem cartItem = new CartItem();
        cartItem.setShoppingCart(savedCart);
        cartItem.setBook(savedBook);
        cartItem.setQuantity(2);

        CartItem savedCartItem = cartItemRepository.save(cartItem);

        Optional<CartItem> result = cartItemRepository
                .findByShoppingCartIdAndBookId(savedCart.getId(), savedBook.getId());

        assertTrue(result.isPresent());
        assertEquals(savedCartItem.getId(), result.get().getId());
        assertEquals(2, result.get().getQuantity());
    }

    @Test
    void findByIdAndShoppingCartId_WithExistingCartItem_ShouldReturnCartItem() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password");
        user.setFirstName("Jane");
        user.setLastName("Do");

        User savedUser = userRepository.save(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setUser(savedUser);

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Doe");
        book.setIsbn("168-1684967882");
        book.setPrice(BigDecimal.valueOf(45));
        book.setCoverImage("https://example.com/book2.jpg");
        book.setDescription("magic magic magic");

        Book savedBook = bookRepository.save(book);
        ShoppingCart savedCart = shoppingCartRepository.save(shoppingCart);

        CartItem cartItem = new CartItem();
        cartItem.setShoppingCart(savedCart);
        cartItem.setBook(savedBook);
        cartItem.setQuantity(3);

        CartItem savedCartItem = cartItemRepository.save(cartItem);

        Optional<CartItem> result = cartItemRepository
                .findByIdAndShoppingCartId(savedCartItem.getId(), savedCart.getId());

        assertTrue(result.isPresent());
        assertEquals(savedCartItem.getId(), result.get().getId());
        assertEquals(3, result.get().getQuantity());
    }

    @Test
    void existsByIdAndShoppingCartId_WithExistingCartItem_ShouldReturnTrue() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPassword("password");
        user.setFirstName("Alex");
        user.setLastName("Smith");

        User savedUser = userRepository.save(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setUser(savedUser);

        Book book = new Book();
        book.setTitle("Neverland");
        book.setAuthor("John Doe");
        book.setIsbn("168-1684967883");
        book.setPrice(BigDecimal.valueOf(55));
        book.setCoverImage("https://example.com/book3.jpg");
        book.setDescription("magic magic magic");

        Book savedBook = bookRepository.save(book);
        ShoppingCart savedCart = shoppingCartRepository.save(shoppingCart);

        CartItem cartItem = new CartItem();
        cartItem.setShoppingCart(savedCart);
        cartItem.setBook(savedBook);
        cartItem.setQuantity(1);

        CartItem savedCartItem = cartItemRepository.save(cartItem);

        boolean result = cartItemRepository.existsByIdAndShoppingCartId(
                savedCartItem.getId(),
                savedCart.getId()
        );

        assertTrue(result);
    }

    @Test
    void existsByIdAndShoppingCartId_WithNonExistingCartItem_ShouldReturnFalse() {
        boolean result = cartItemRepository.existsByIdAndShoppingCartId(999L, 999L);

        assertFalse(result);
    }
}
