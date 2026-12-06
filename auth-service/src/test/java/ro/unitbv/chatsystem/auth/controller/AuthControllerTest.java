package ro.unitbv.chatsystem.auth.controller;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ro.unitbv.chatsystem.auth.dto.request.LoginRequest;
import ro.unitbv.chatsystem.auth.dto.request.RegisterRequest;
import ro.unitbv.chatsystem.auth.dto.response.AuthResponse;
import ro.unitbv.chatsystem.auth.dto.response.TokenValidationResponse;
import ro.unitbv.chatsystem.auth.dto.response.UserResponse;
import ro.unitbv.chatsystem.auth.entity.Role;
import ro.unitbv.chatsystem.auth.entity.User;
import ro.unitbv.chatsystem.auth.security.JwtService;
import ro.unitbv.chatsystem.auth.service.AuthService;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private static final UUID USER_ID = UUID.fromString("1b490b4e-d5a2-4c36-9925-21b25e4b2167");
    private static final AuthResponse AUTH_RESPONSE = new AuthResponse("token", USER_ID, "ana", Role.USER);

    @Mock
    private AuthService authService;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthController authController;

    @Test
    void registerDelegatesToAuthService() {
        RegisterRequest request = new RegisterRequest("ana", "ana@test.ro", "Pass123!");
        when(authService.register(request)).thenReturn(AUTH_RESPONSE);

        assertEquals(AUTH_RESPONSE, authController.register(request));
    }

    @Test
    void loginDelegatesToAuthService() {
        LoginRequest request = new LoginRequest("ana", "Pass123!");
        when(authService.login(request)).thenReturn(AUTH_RESPONSE);

        assertEquals(AUTH_RESPONSE, authController.login(request));
    }

    @Test
    void validateReturnsUserDataForValidToken() {
        when(jwtService.extractUserId("valid-token")).thenReturn(USER_ID);
        when(authService.getCurrentUser(USER_ID)).thenReturn(
                new UserResponse(USER_ID, "ana", "ana@test.ro", Role.USER, User.Status.ONLINE));

        TokenValidationResponse response = authController.validate("Bearer valid-token");

        assertEquals(new TokenValidationResponse(true, USER_ID, "ana", Role.USER), response);
    }

    @Test
    void validateRejectsMissingAuthorizationHeader() {
        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> authController.validate(null));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(jwtService, authService);
    }

    @Test
    void validateRejectsHeaderWithoutBearerPrefix() {
        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> authController.validate("Basic abc"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void validateRejectsInvalidToken() {
        when(jwtService.extractUserId("bad-token")).thenThrow(new JwtException("invalid"));

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> authController.validate("Bearer bad-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals("Invalid or expired token", exception.getReason());
        verifyNoInteractions(authService);
    }
}
