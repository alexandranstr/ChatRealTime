package ro.unitbv.chatsystem.chat.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageResponse(

        UUID id,
        UUID conversationId,
        UUID senderId,
        UUID clientMessageId,
        String content,
        Instant createdAt,
        List<MessageReceiptResponse> receipts

) {
}