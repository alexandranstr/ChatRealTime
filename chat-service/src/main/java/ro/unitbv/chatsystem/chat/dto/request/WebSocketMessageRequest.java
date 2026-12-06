package ro.unitbv.chatsystem.chat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record WebSocketMessageRequest(
        @NotNull UUID conversationId,
        @NotNull UUID clientMessageId,
        @NotBlank String content
) {
}