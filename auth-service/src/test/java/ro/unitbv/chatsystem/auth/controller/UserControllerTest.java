package ro.unitbv.chatsystem.auth.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ro.unitbv.chatsystem.auth.dto.response.UserResponse;
import ro.unitbv.chatsystem.auth.entity.Role;
import ro.unitbv.chatsystem.auth.entity.User;
import ro.unitbv.chatsystem.auth.service.AuthService;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    private static final UUID USER_ID = UUID.fromString("1b490b4e-d5a2-4c36-9925-21b25e4b2167");
    private static final UserResponse USER =
            new UserResponse(USER_ID, "ana", "ana@test.ro", Role.USER, User.Status.ONLINE);

    @Mock
    private AuthService authService;

    @InjectMocks
    private UserController userController;

    @Test
    void getCurrentUserReturnsAuthenticatedUser() {
        when(authService.getCurrentUser(USER_ID)).thenReturn(USER);

        assertEquals(USER, userController.getCurrentUser(USER_ID));
    }

    @Test
    void getCurrentUserRequiresUserIdHeader() {
        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> userController.getCurrentUser(null));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(authService);
    }

    @Test
    void getAllUsersReturnsUserList() {
        when(authService.getAllUsers()).thenReturn(List.of(USER));

        assertEquals(List.of(USER), userController.getAllUsers(USER_ID));
    }

    @Test
    void getAllUsersRequiresUserIdHeader() {
        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> userController.getAllUsers(null));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(authService);
    }
}
