package com.example.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.dto.request.OrderRequestDto;
import com.example.dto.request.StatusRequestDto;
import com.example.dto.response.OrderItemResponseDto;
import com.example.dto.response.OrderResponseDto;
import com.example.entity.Book;
import com.example.entity.CartItem;
import com.example.entity.Order;
import com.example.entity.OrderItem;
import com.example.entity.ShoppingCart;
import com.example.entity.User;
import com.example.mapper.OrderItemMapper;
import com.example.mapper.OrderMapper;
import com.example.repository.OrderItemRepository;
import com.example.repository.OrderRepository;
import com.example.repository.ShoppingCartRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {
    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ShoppingCartRepository shoppingCartRepository;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemMapper orderItemMapper;

    @InjectMocks
    private OrderServiceImpl orderService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Get order history should return current user's orders")
    void getOrderHistory_ShouldReturnCurrentUserOrders() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        Order order = new Order();
        order.setId(10L);
        order.setUser(user);

        Pageable pageable = PageRequest.of(0, 10);

        OrderResponseDto expectedResponse = new OrderResponseDto(
                10L,
                1L,
                List.of(),
                LocalDateTime.now(),
                new BigDecimal("100.00"),
                "PENDING"
        );

        Page<Order> orders = new PageImpl<>(List.of(order));

        when(orderRepository.findAllByUserId(user.getId(), pageable))
                .thenReturn(orders);
        when(orderMapper.toDto(order)).thenReturn(expectedResponse);

        Page<OrderResponseDto> actualResponse =
                orderService.getOrderHistory(pageable);

        assertEquals(1, actualResponse.getTotalElements());
        assertEquals(expectedResponse, actualResponse.getContent().get(0));

        verify(orderRepository).findAllByUserId(user.getId(), pageable);
        verify(orderMapper).toDto(order);
    }

    @Test
    @DisplayName("Add order should create order and clear shopping cart")
    void addOrder_WithNonEmptyCart_ShouldCreateOrderAndClearCart() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart cart = new ShoppingCart();
        cart.setId(1L);
        cart.setUser(user);

        Book firstBook = new Book();
        firstBook.setId(10L);
        firstBook.setPrice(new BigDecimal("20.00"));

        CartItem firstCartItem = new CartItem();
        firstCartItem.setShoppingCart(cart);
        firstCartItem.setBook(firstBook);
        firstCartItem.setQuantity(2);

        Book secondBook = new Book();
        secondBook.setId(11L);
        secondBook.setPrice(new BigDecimal("15.00"));

        CartItem secondCartItem = new CartItem();
        secondCartItem.setShoppingCart(cart);
        secondCartItem.setBook(secondBook);
        secondCartItem.setQuantity(1);

        cart.getCartItems().add(firstCartItem);
        cart.getCartItems().add(secondCartItem);

        OrderRequestDto requestDto =
                new OrderRequestDto("Main Street 10");

        OrderResponseDto expectedResponse = new OrderResponseDto(
                1L,
                1L,
                List.of(),
                LocalDateTime.now(),
                new BigDecimal("55.00"),
                "PENDING"
        );

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(cart));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(orderMapper.toDto(any(Order.class)))
                .thenReturn(expectedResponse);

        OrderResponseDto actualResponse = orderService.addOrder(requestDto);

        ArgumentCaptor<Order> orderCaptor =
                ArgumentCaptor.forClass(Order.class);

        verify(orderRepository).save(orderCaptor.capture());

        Order savedOrder = orderCaptor.getValue();

        assertEquals(expectedResponse, actualResponse);
        assertEquals(user, savedOrder.getUser());
        assertEquals("Main Street 10", savedOrder.getShippingAddress());
        assertEquals(Order.Status.PENDING, savedOrder.getStatus());
        assertEquals(new BigDecimal("55.00"), savedOrder.getTotal());
        assertEquals(2, savedOrder.getOrderItems().size());
        assertTrue(cart.getCartItems().isEmpty());

        verify(shoppingCartRepository).findByUserId(user.getId());
        verify(orderMapper).toDto(savedOrder);
    }

    @Test
    @DisplayName("Add order without existing cart should throw exception")
    void addOrder_WithNonExistingCart_ShouldThrowException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> orderService.addOrder(new OrderRequestDto("Main Street 10"))
        );

        assertEquals(
                "Shopping cart was not found with id: 1",
                exception.getMessage()
        );

        verify(orderRepository, never()).save(any(Order.class));
        verify(orderMapper, never()).toDto(any(Order.class));
    }

    @Test
    @DisplayName("Add order from empty cart should throw exception")
    void addOrder_WithEmptyCart_ShouldThrowException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        ShoppingCart cart = new ShoppingCart();
        cart.setId(1L);
        cart.setUser(user);

        when(shoppingCartRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(cart));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> orderService.addOrder(new OrderRequestDto("Main Street 10"))
        );

        assertEquals(
                "Cannot create an order from an empty cart",
                exception.getMessage()
        );

        verify(orderRepository, never()).save(any(Order.class));
        verify(orderMapper, never()).toDto(any(Order.class));
    }

    @Test
    @DisplayName("Update order status should update and return order")
    void updateOrderStatus_ShouldUpdateOrderStatus() {
        Order order = new Order();
        order.setId(1L);
        order.setStatus(Order.Status.PENDING);

        StatusRequestDto requestDto = new StatusRequestDto(Order.Status.DELIVERED);

        OrderResponseDto expectedResponse = new OrderResponseDto(
                1L, 1L, List.of(), LocalDateTime.now(),
                new BigDecimal("100.00"), "DELIVERED"
        );

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderMapper.toDto(order)).thenReturn(expectedResponse);

        OrderResponseDto actualResponse = orderService.updateOrderStatus(1L, requestDto);

        assertEquals(Order.Status.DELIVERED, order.getStatus());
        assertEquals(expectedResponse, actualResponse);

        verify(orderRepository).findById(1L);
        verify(orderRepository).save(order);
        verify(orderMapper).toDto(order);
    }

    @Test
    @DisplayName("Update non-existing order status should throw exception")
    void updateOrderStatus_WithNonExistingOrder_ShouldThrowException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> orderService.updateOrderStatus(
                        1L,
                        new StatusRequestDto(Order.Status.DELIVERED)
                )
        );

        assertEquals("Order was not found with id:1", exception.getMessage());

        verify(orderRepository).findById(1L);
        verify(orderRepository, never()).save(any(Order.class));
        verify(orderMapper, never()).toDto(any(Order.class));
    }

    @Test
    @DisplayName("Get all order items should return items of current user's order")
    void getAllOrderItems_ShouldReturnOrderItems() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        Order order = new Order();
        order.setId(10L);
        order.setUser(user);

        OrderItem orderItem = new OrderItem();
        orderItem.setId(100L);
        orderItem.setOrder(order);

        Pageable pageable = PageRequest.of(0, 10);
        OrderItemResponseDto expectedResponse =
                new OrderItemResponseDto(100L, 20L, 2);
        Page<OrderItem> orderItems = new PageImpl<>(List.of(orderItem));

        when(orderRepository.findByIdAndUserId(10L, user.getId()))
                .thenReturn(Optional.of(order));
        when(orderItemRepository.findAllByOrderId(10L, pageable))
                .thenReturn(orderItems);
        when(orderItemMapper.toDto(orderItem)).thenReturn(expectedResponse);

        Page<OrderItemResponseDto> actualResponse =
                orderService.getAllOrderItems(10L, pageable);

        assertEquals(1, actualResponse.getTotalElements());
        assertEquals(expectedResponse, actualResponse.getContent().get(0));

        verify(orderRepository).findByIdAndUserId(10L, user.getId());
        verify(orderItemRepository).findAllByOrderId(10L, pageable);
        verify(orderItemMapper).toDto(orderItem);
    }

    @Test
    @DisplayName("Get order items of another user's order should throw exception")
    void getAllOrderItems_WithAnotherUsersOrder_ShouldThrowException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        when(orderRepository.findByIdAndUserId(10L, user.getId()))
                .thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> orderService.getAllOrderItems(10L, PageRequest.of(0, 10))
        );

        assertEquals("Order not found for the current user", exception.getMessage());

        verify(orderRepository).findByIdAndUserId(10L, user.getId());
        verify(orderItemRepository, never()).findAllByOrderId(anyLong(), any(Pageable.class));
        verify(orderItemMapper, never()).toDto(any(OrderItem.class));
    }

    @Test
    @DisplayName("Get order item should return item of current user's order")
    void getOrderItem_ShouldReturnOrderItem() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        Order order = new Order();
        order.setId(10L);
        order.setUser(user);

        OrderItem orderItem = new OrderItem();
        orderItem.setId(100L);
        orderItem.setOrder(order);

        OrderItemResponseDto expectedResponse =
                new OrderItemResponseDto(100L, 20L, 2);

        when(orderRepository.findByIdAndUserId(10L, user.getId()))
                .thenReturn(Optional.of(order));
        when(orderItemRepository.findByIdAndOrderId(100L, 10L))
                .thenReturn(Optional.of(orderItem));
        when(orderItemMapper.toDto(orderItem)).thenReturn(expectedResponse);

        OrderItemResponseDto actualResponse = orderService.getOrderItem(10L, 100L);

        assertEquals(expectedResponse, actualResponse);

        verify(orderRepository).findByIdAndUserId(10L, user.getId());
        verify(orderItemRepository).findByIdAndOrderId(100L, 10L);
        verify(orderItemMapper).toDto(orderItem);
    }

    @Test
    @DisplayName("Get non-existing order item should throw exception")
    void getOrderItem_WithNonExistingOrderItem_ShouldThrowException() {
        User user = new User();
        user.setId(1L);
        setUpSecurityContext(user);

        Order order = new Order();
        order.setId(10L);
        order.setUser(user);

        when(orderRepository.findByIdAndUserId(10L, user.getId()))
                .thenReturn(Optional.of(order));
        when(orderItemRepository.findByIdAndOrderId(100L, 10L))
                .thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> orderService.getOrderItem(10L, 100L)
        );

        assertEquals("Order item not found", exception.getMessage());

        verify(orderRepository).findByIdAndUserId(10L, user.getId());
        verify(orderItemRepository).findByIdAndOrderId(100L, 10L);
        verify(orderItemMapper, never()).toDto(any(OrderItem.class));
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
