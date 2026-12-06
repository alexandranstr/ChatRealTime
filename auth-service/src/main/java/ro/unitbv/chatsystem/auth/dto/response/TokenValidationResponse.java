package ro.unitbv.chatsystem.auth.dto.response;

import ro.unitbv.chatsystem.auth.entity.Role;

import java.util.UUID;

public record TokenValidationResponse(
        boolean valid,
        UUID userId,
        String username,
        Role role
) {
}