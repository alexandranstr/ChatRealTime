package ro.unitbv.chatsystem.chat.dto.response;

import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;

import java.time.Instant;
import java.util.UUID;

public record MessageReceiptResponse(

        UUID messageId,
        UUID userId,
        ReceiptStatus status,
        Instant updatedAt

) {
}