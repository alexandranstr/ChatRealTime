package ro.unitbv.chatsystem.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ro.unitbv.chatsystem.auth.dto.response.UserResponse;
import ro.unitbv.chatsystem.auth.service.AuthService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(
            @RequestHeader(value = "X-User-Id", required = false) UUID userId
    ) {
        requireUserId(userId);
        return authService.getCurrentUser(userId);
    }

    @GetMapping
    public List<UserResponse> getAllUsers(
            @RequestHeader(value = "X-User-Id", required = false) UUID userId
    ) {
        requireUserId(userId);
        return authService.getAllUsers();
    }

    private void requireUserId(UUID userId) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Authenticated user is required"
            );
        }
    }
}