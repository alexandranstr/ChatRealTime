package ro.unitbv.chatsystem.chat.dto.response;

import ro.unitbv.chatsystem.chat.entity.enums.ParticipantRole;

import java.time.Instant;
import java.util.UUID;

public record ParticipantResponse(

        UUID userId,
        ParticipantRole role,
        Instant joinedAt

) {
}