package ro.unitbv.chatsystem.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import ro.unitbv.chatsystem.auth.dto.request.LoginRequest;
import ro.unitbv.chatsystem.auth.dto.request.RegisterRequest;
import ro.unitbv.chatsystem.auth.dto.response.AuthResponse;
import ro.unitbv.chatsystem.auth.dto.response.UserResponse;
import ro.unitbv.chatsystem.auth.entity.Role;
import ro.unitbv.chatsystem.auth.entity.User;
import ro.unitbv.chatsystem.auth.repository.UserRepository;
import ro.unitbv.chatsystem.auth.security.JwtService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final UUID USER_ID =
            UUID.fromString("1b490b4e-d5a2-4c36-9925-21b25e4b2167");
    private static final String USERNAME = "ana";
    private static final String EMAIL = "ana@test.ro";
    private static final String PASSWORD = "Pass123!";
    private static final String PASSWORD_HASH = "test-password-hash";
    private static final String TOKEN = "test-token";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User user;
    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        user = new User(USERNAME, EMAIL, PASSWORD_HASH);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        registerRequest = new RegisterRequest(USERNAME, EMAIL, PASSWORD);
    }

    @Test
    void registerSavesUserWithHashedPasswordAndReturnsToken() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(PASSWORD_HASH);
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(jwtService.generateToken(user)).thenReturn(TOKEN);

        AuthResponse response = authService.register(registerRequest);

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals(USERNAME, savedUser.getValue().getUsername());
        assertEquals(EMAIL, savedUser.getValue().getEmail());
        assertEquals(PASSWORD_HASH, savedUser.getValue().getPasswordHash());
        assertEquals(new AuthResponse(TOKEN, USER_ID, USERNAME, Role.USER), response);
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(userRepository.existsByUsername(USERNAME)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(registerRequest)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Username is already in use", exception.getReason());
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(registerRequest)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Email is already in use", exception.getReason());
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void loginSetsUserOnlineAndReturnsToken() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH)).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn(TOKEN);

        AuthResponse response = authService.login(new LoginRequest(USERNAME, PASSWORD));

        assertEquals(User.Status.ONLINE, user.getStatus());
        assertEquals(new AuthResponse(TOKEN, USER_ID, USERNAME, Role.USER), response);
    }

    @Test
    void loginRejectsWrongPassword() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", PASSWORD_HASH)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest(USERNAME, "wrong-password"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals(User.Status.OFFLINE, user.getStatus());
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginRejectsUnknownUsername() {
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new LoginRequest(USERNAME, PASSWORD))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void getCurrentUserReturnsProfile() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        UserResponse response = authService.getCurrentUser(USER_ID);

        assertEquals(
                new UserResponse(USER_ID, USERNAME, EMAIL, Role.USER, User.Status.OFFLINE),
                response
        );
    }

    @Test
    void getCurrentUserRejectsUnknownId() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.getCurrentUser(USER_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void getAllUsersReturnsProfiles() {
        when(userRepository.findAll()).thenReturn(List.of(user));

        List<UserResponse> response = authService.getAllUsers();

        assertEquals(
                List.of(new UserResponse(
                        USER_ID, USERNAME, EMAIL, Role.USER, User.Status.OFFLINE
                )),
                response
        );
    }
}