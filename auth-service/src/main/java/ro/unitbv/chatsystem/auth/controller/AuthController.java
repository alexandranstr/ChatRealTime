package ro.unitbv.chatsystem.auth.controller;

import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ro.unitbv.chatsystem.auth.dto.request.LoginRequest;
import ro.unitbv.chatsystem.auth.dto.request.RegisterRequest;
import ro.unitbv.chatsystem.auth.dto.response.AuthResponse;
import ro.unitbv.chatsystem.auth.dto.response.TokenValidationResponse;
import ro.unitbv.chatsystem.auth.dto.response.UserResponse;
import ro.unitbv.chatsystem.auth.security.JwtService;
import ro.unitbv.chatsystem.auth.service.AuthService;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/validate")
    public TokenValidationResponse validate(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization
    ) {
        UUID userId = readUserId(authorization);
        UserResponse user = authService.getCurrentUser(userId);

        return new TokenValidationResponse(
                true, user.id(), user.username(), user.role()
        );
    }

    private UUID readUserId(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Bearer token is required"
            );
        }

        String token = authorization.substring(BEARER_PREFIX.length()).trim();

        try {
            return jwtService.extractUserId(token);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid or expired token"
            );
        }
    }
}