package com.example.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.dto.request.UserRegistrationRequestDto;
import com.example.dto.response.UserResponseDto;
import com.example.entity.Role;
import com.example.entity.User;
import com.example.exception.RegistrationException;
import com.example.mapper.UserMapper;
import com.example.repository.RoleRepository;
import com.example.repository.UserRepository;
import com.example.service.ShoppingCartService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private ShoppingCartService shoppingCartService;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("Register should save user and create shopping cart")
    void register_WithValidData_ShouldRegisterUser() {
        UserRegistrationRequestDto requestDto = new UserRegistrationRequestDto();
        requestDto.setEmail("user@example.com");
        requestDto.setPassword("password123");
        requestDto.setRepeatPassword("password123");
        requestDto.setFirstName("Tom");
        requestDto.setLastName("Smith");

        User user = new User();
        user.setEmail("user@example.com");

        UserResponseDto expectedDto = new UserResponseDto();
        expectedDto.setEmail("user@example.com");

        when(userRepository.existsByEmail("user@example.com"))
                .thenReturn(false);

        when(userMapper.toEntity(requestDto))
                .thenReturn(user);

        Role userRole = new Role();

        when(passwordEncoder.encode("password123"))
                .thenReturn("encodedPassword");

        when(roleRepository.findByRoleName(Role.RoleName.USER))
                .thenReturn(Optional.of(userRole));

        when(userMapper.toDto(user))
                .thenReturn(expectedDto);

        UserResponseDto actualDto = userService.register(requestDto);

        assertNotNull(actualDto);
        assertEquals(expectedDto, actualDto);

        verify(userRepository).existsByEmail("user@example.com");
        verify(passwordEncoder).encode("password123");
        verify(userRepository).save(user);
        verify(shoppingCartService).createShoppingCart(user);

        assertEquals("encodedPassword", user.getPassword());
        assertTrue(user.getRoles().contains(userRole));
        verify(roleRepository).findByRoleName(Role.RoleName.USER);
    }

    @Test
    @DisplayName("Register with existing email should throw RegistrationException")
    void register_WithExistingEmail_ShouldThrowRegistrationException() {
        UserRegistrationRequestDto requestDto = new UserRegistrationRequestDto();
        requestDto.setEmail("user@example.com");
        requestDto.setPassword("password123");
        requestDto.setRepeatPassword("password123");
        requestDto.setFirstName("Tom");
        requestDto.setLastName("Smith");

        when(userRepository.existsByEmail("user@example.com"))
                .thenReturn(true);

        assertThrows(
                RegistrationException.class,
                () -> userService.register(requestDto)
        );

        verify(userRepository).existsByEmail("user@example.com");
        verify(userRepository, never()).save(any(User.class));
        verify(shoppingCartService, never()).createShoppingCart(any(User.class));
    }

    @Test
    @DisplayName("Register when user role is missing should throw RuntimeException")
    void register_WithMissingUserRole_ShouldThrowRuntimeException() {
        UserRegistrationRequestDto requestDto = new UserRegistrationRequestDto();
        requestDto.setEmail("user@example.com");
        requestDto.setPassword("password123");
        requestDto.setRepeatPassword("password123");
        requestDto.setFirstName("Tom");
        requestDto.setLastName("Smith");

        User user = new User();

        when(userRepository.existsByEmail("user@example.com"))
                .thenReturn(false);

        when(userMapper.toEntity(requestDto))
                .thenReturn(user);

        when(passwordEncoder.encode("password123"))
                .thenReturn("encodedPassword");

        when(roleRepository.findByRoleName(Role.RoleName.USER))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> userService.register(requestDto)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(shoppingCartService, never()).createShoppingCart(any(User.class));
    }
}
