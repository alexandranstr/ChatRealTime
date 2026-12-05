package ro.unitbv.chatsystem.chat.dto.response;

import java.time.Instant;

public record ErrorResponse(

        Instant timestamp,
        int status,
        String error,
        String message,
        String path

) {
}