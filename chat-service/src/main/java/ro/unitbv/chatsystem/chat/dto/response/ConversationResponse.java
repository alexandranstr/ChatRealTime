package ro.unitbv.chatsystem.chat.dto.response;

import ro.unitbv.chatsystem.chat.entity.enums.ConversationType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConversationResponse(

        UUID id,
        ConversationType type,
        String name,
        UUID createdBy,
        Instant createdAt,
        List<ParticipantResponse> participants

) {
}