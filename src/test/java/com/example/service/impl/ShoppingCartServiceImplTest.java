package com.example.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.dto.request.CartItemRequestDto;
import com.example.dto.request.QuantityCartItemRequestDto;
import com.example.dto.response.ShoppingCartResponseDto;
import com.example.entity.Book;
import com.example.entity.CartItem;
import com.example.entity.ShoppingCart;
import com.example.entity.User;
import com.example.mapper.ShoppingCartMapper;
import com.example.repository.BookRepository;
import com.example.repository.CartItemRepository;
import com.example.repository.ShoppingCartRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceImplTest {
    @Mock
    private ShoppingCartRepository shoppingCartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private ShoppingCartMapper mapper;

    @InjectMocks
    private ShoppingCartServiceImpl shoppingCartService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Get cart should return shopping cart")
    void getCart_ShouldReturnShoppingCartResponseDto() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        ShoppingCartResponseDto expectedResponse =
                new ShoppingCartResponseDto(1L, 1L, List.of());

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(mapper.toDto(shoppingCart)).thenReturn(expectedResponse);

        ShoppingCartResponseDto actualResponse = shoppingCartService.getCart();

        assertEquals(expectedResponse, actualResponse);

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(mapper).toDto(shoppingCart);
    }

    @Test
    @DisplayName("Get cart should throw exception when cart does not exist")
    void getCart_WithNonExistingCart_ShouldThrowEntityNotFoundException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> shoppingCartService.getCart()
        );

        assertEquals("Shopping cart was not found", exception.getMessage());

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(mapper, never()).toDto(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Save cart item should add a new book to cart")
    void save_WithNewBook_ShouldAddCartItemToShoppingCart() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        Book book = new Book();
        book.setId(10L);
        book.setTitle("Neverland");

        CartItemRequestDto requestDto = new CartItemRequestDto(10L, 2);

        ShoppingCartResponseDto expectedResponse =
                new ShoppingCartResponseDto(1L, 1L, List.of());

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(bookRepository.findById(10L))
                .thenReturn(Optional.of(book));
        when(cartItemRepository.findByShoppingCartIdAndBookId(1L, 10L))
                .thenReturn(Optional.empty());
        when(cartItemRepository.save(any(CartItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toDto(shoppingCart)).thenReturn(expectedResponse);

        ShoppingCartResponseDto actualResponse = shoppingCartService.save(requestDto);

        assertEquals(expectedResponse, actualResponse);
        assertEquals(1, shoppingCart.getCartItems().size());

        CartItem savedCartItem = shoppingCart.getCartItems().iterator().next();

        assertEquals(book, savedCartItem.getBook());
        assertEquals(shoppingCart, savedCartItem.getShoppingCart());
        assertEquals(2, savedCartItem.getQuantity());

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(bookRepository).findById(10L);
        verify(cartItemRepository).findByShoppingCartIdAndBookId(1L, 10L);
        verify(cartItemRepository).save(savedCartItem);
        verify(mapper).toDto(shoppingCart);
    }

    @Test
    @DisplayName("Save cart item should increase quantity for existing book")
    void save_WithExistingBook_ShouldIncreaseCartItemQuantity() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        Book book = new Book();
        book.setId(10L);
        book.setTitle("Neverland");

        CartItem existingCartItem = new CartItem();
        existingCartItem.setId(5L);
        existingCartItem.setShoppingCart(shoppingCart);
        existingCartItem.setBook(book);
        existingCartItem.setQuantity(2);

        shoppingCart.getCartItems().add(existingCartItem);

        CartItemRequestDto requestDto = new CartItemRequestDto(10L, 3);

        ShoppingCartResponseDto expectedResponse =
                new ShoppingCartResponseDto(1L, 1L, List.of());

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(bookRepository.findById(10L))
                .thenReturn(Optional.of(book));
        when(cartItemRepository.findByShoppingCartIdAndBookId(1L, 10L))
                .thenReturn(Optional.of(existingCartItem));
        when(cartItemRepository.save(existingCartItem))
                .thenReturn(existingCartItem);
        when(mapper.toDto(shoppingCart))
                .thenReturn(expectedResponse);

        ShoppingCartResponseDto actualResponse = shoppingCartService.save(requestDto);

        assertEquals(expectedResponse, actualResponse);
        assertEquals(5, existingCartItem.getQuantity());
        assertEquals(1, shoppingCart.getCartItems().size());

        verify(cartItemRepository).save(existingCartItem);
        verify(mapper).toDto(shoppingCart);
    }

    @Test
    @DisplayName("Save cart item should throw exception when book does not exist")
    void save_WithNonExistingBook_ShouldThrowEntityNotFoundException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        CartItemRequestDto requestDto = new CartItemRequestDto(10L, 2);

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(bookRepository.findById(10L))
                .thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> shoppingCartService.save(requestDto)
        );

        assertEquals(
                "Book was not found with id : 10",
                exception.getMessage()
        );

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(bookRepository).findById(10L);
        verify(cartItemRepository, never())
                .findByShoppingCartIdAndBookId(anyLong(), anyLong());
        verify(cartItemRepository, never()).save(any(CartItem.class));
        verify(mapper, never()).toDto(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Update cart item should update quantity")
    void update_WithExistingCartItem_ShouldUpdateQuantity() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        CartItem cartItem = new CartItem();
        cartItem.setId(5L);
        cartItem.setShoppingCart(shoppingCart);
        cartItem.setQuantity(2);

        QuantityCartItemRequestDto requestDto =
                new QuantityCartItemRequestDto(5);

        ShoppingCartResponseDto expectedResponse =
                new ShoppingCartResponseDto(1L, 1L, List.of());

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(cartItemRepository.findByIdAndShoppingCartId(5L, 1L))
                .thenReturn(Optional.of(cartItem));
        when(cartItemRepository.save(cartItem)).thenReturn(cartItem);
        when(mapper.toDto(shoppingCart)).thenReturn(expectedResponse);

        ShoppingCartResponseDto actualResponse =
                shoppingCartService.update(5L, requestDto);

        assertEquals(expectedResponse, actualResponse);
        assertEquals(5, cartItem.getQuantity());

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(cartItemRepository).findByIdAndShoppingCartId(5L, 1L);
        verify(cartItemRepository).save(cartItem);
        verify(mapper).toDto(shoppingCart);
    }

    @Test
    @DisplayName("Update cart item should throw exception when cart item does not exist")
    void update_WithNonExistingCartItem_ShouldThrowEntityNotFoundException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        QuantityCartItemRequestDto requestDto =
                new QuantityCartItemRequestDto(5);

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(cartItemRepository.findByIdAndShoppingCartId(10L, 1L))
                .thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> shoppingCartService.update(10L, requestDto)
        );

        assertEquals(
                "Cart item was not found in the current user's cart",
                exception.getMessage()
        );

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(cartItemRepository).findByIdAndShoppingCartId(10L, 1L);
        verify(cartItemRepository, never()).save(any(CartItem.class));
        verify(mapper, never()).toDto(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Delete cart item should delete existing cart item")
    void deleteById_WithExistingCartItem_ShouldDeleteCartItem() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(cartItemRepository.existsByIdAndShoppingCartId(5L, 1L))
                .thenReturn(true);

        shoppingCartService.deleteById(5L);

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(cartItemRepository).existsByIdAndShoppingCartId(5L, 1L);
        verify(cartItemRepository).deleteById(5L);
    }

    @Test
    @DisplayName("Delete cart item should throw exception when cart item does not exist")
    void deleteById_WithNonExistingCartItem_ShouldThrowEntityNotFoundException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setId(1L);
        shoppingCart.setUser(user);

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(shoppingCart));
        when(cartItemRepository.existsByIdAndShoppingCartId(10L, 1L))
                .thenReturn(false);

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> shoppingCartService.deleteById(10L)
        );

        assertEquals(
                "Cart item was not found in the current user's cart",
                exception.getMessage()
        );

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(cartItemRepository).existsByIdAndShoppingCartId(10L, 1L);
        verify(cartItemRepository, never()).deleteById(10L);
    }

    @Test
    @DisplayName("Create shopping cart should create and save cart for user")
    void createShoppingCart_ShouldCreateAndSaveShoppingCart() {
        User user = new User();
        user.setId(1L);

        shoppingCartService.createShoppingCart(user);

        ArgumentCaptor<ShoppingCart> captor =
                ArgumentCaptor.forClass(ShoppingCart.class);

        verify(shoppingCartRepository).save(captor.capture());

        ShoppingCart savedCart = captor.getValue();

        assertSame(user, savedCart.getUser());
    }

    private void setUpSecurityContext(User user) {
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        user.getAuthorities()
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
