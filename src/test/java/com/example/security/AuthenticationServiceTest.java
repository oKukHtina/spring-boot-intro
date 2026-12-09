package com.example.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.dto.request.UserLoginRequestDto;
import com.example.dto.response.UserLoginResponseDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    @DisplayName("login with valid credentials should return JWT token")
    void login_WithValidCredentials_ShouldReturnToken() {
        UserLoginRequestDto request = new UserLoginRequestDto(
                "user@example.com",
                "password123"
        );

        UserDetails userDetails = User.withUsername("user@example.com")
                .password("password123")
                .authorities("USER")
                .build();

        Authentication authentication = mock(Authentication.class);

        when(authenticationManager.authenticate(any(
                UsernamePasswordAuthenticationToken.class
        ))).thenReturn(authentication);

        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(jwtUtil.generateToken("user@example.com"))
                .thenReturn("jwt-token");

        UserLoginResponseDto result = authenticationService.login(request);

        assertNotNull(result);
        assertEquals("jwt-token", result.token());

        verify(authenticationManager).authenticate(any(
                UsernamePasswordAuthenticationToken.class
        ));
        verify(jwtUtil).generateToken("user@example.com");
    }

    @Test
    @DisplayName("login with invalid credentials should throw exception")
    void login_WithInvalidCredentials_ShouldThrowException() {
        UserLoginRequestDto request = new UserLoginRequestDto(
                "user@example.com",
                "wrongPassword"
        );

        when(authenticationManager.authenticate(any(
                UsernamePasswordAuthenticationToken.class
        ))).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(
                BadCredentialsException.class,
                () -> authenticationService.login(request)
        );

        verify(authenticationManager).authenticate(any(
                UsernamePasswordAuthenticationToken.class
        ));
        verify(jwtUtil, never()).generateToken(anyString());
    }
}
