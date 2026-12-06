package ro.unitbv.chatsystem.auth.dto.response;

import ro.unitbv.chatsystem.auth.entity.Role;
import ro.unitbv.chatsystem.auth.entity.User;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String email,
        Role role,
        User.Status status
) {
}