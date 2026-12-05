package ro.unitbv.chatsystem.chat.dto.request;

import jakarta.validation.constraints.NotNull;
import ro.unitbv.chatsystem.chat.entity.enums.ConversationType;

import java.util.List;
import java.util.UUID;

public record CreateConversationRequest(

        @NotNull
        ConversationType type,

        String name,

        @NotNull
        List<@NotNull UUID> participantIds

) {
}