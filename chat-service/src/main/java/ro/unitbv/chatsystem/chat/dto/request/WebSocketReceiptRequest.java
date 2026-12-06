package ro.unitbv.chatsystem.chat.dto.request;

import jakarta.validation.constraints.NotNull;
import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;

import java.util.UUID;

public record WebSocketReceiptRequest(
        @NotNull UUID messageId,
        @NotNull ReceiptStatus status
) {
}