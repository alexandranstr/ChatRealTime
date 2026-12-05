package ro.unitbv.chatsystem.chat.dto.request;

import jakarta.validation.constraints.NotNull;
import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;

public record UpdateReceiptRequest(

        @NotNull
        ReceiptStatus status

) {
}