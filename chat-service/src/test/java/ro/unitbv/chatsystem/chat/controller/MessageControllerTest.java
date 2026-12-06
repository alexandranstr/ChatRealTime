package ro.unitbv.chatsystem.chat.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ro.unitbv.chatsystem.chat.dto.request.SendMessageRequest;
import ro.unitbv.chatsystem.chat.dto.request.UpdateReceiptRequest;
import ro.unitbv.chatsystem.chat.dto.response.MessageReceiptResponse;
import ro.unitbv.chatsystem.chat.dto.response.MessageResponse;
import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;
import ro.unitbv.chatsystem.chat.service.MessageService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageControllerTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID CONVERSATION_ID = UUID.randomUUID();
    private static final UUID MESSAGE_ID = UUID.randomUUID();
    private static final MessageResponse MESSAGE = new MessageResponse(
            MESSAGE_ID, CONVERSATION_ID, USER_ID, UUID.randomUUID(), "Hello", Instant.now(), List.of());

    @Mock
    private MessageService messageService;

    @InjectMocks
    private MessageController messageController;

    @Test
    void sendMessageReturnsSavedMessage() {
        SendMessageRequest request = new SendMessageRequest(UUID.randomUUID(), "Hello");
        when(messageService.sendMessage(CONVERSATION_ID, USER_ID, request)).thenReturn(MESSAGE);

        ResponseEntity<MessageResponse> response =
                messageController.sendMessage(CONVERSATION_ID, USER_ID, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MESSAGE, response.getBody());
    }

    @Test
    void getConversationMessagesReturnsHistory() {
        when(messageService.getConversationMessages(CONVERSATION_ID, USER_ID)).thenReturn(List.of(MESSAGE));

        ResponseEntity<List<MessageResponse>> response =
                messageController.getConversationMessages(CONVERSATION_ID, USER_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(MESSAGE), response.getBody());
    }

    @Test
    void updateReceiptStatusReturnsUpdatedReceipt() {
        MessageReceiptResponse receipt =
                new MessageReceiptResponse(MESSAGE_ID, USER_ID, ReceiptStatus.READ, Instant.now());
        when(messageService.updateReceiptStatus(MESSAGE_ID, USER_ID, ReceiptStatus.READ)).thenReturn(receipt);

        ResponseEntity<MessageReceiptResponse> response = messageController.updateReceiptStatus(
                MESSAGE_ID, USER_ID, new UpdateReceiptRequest(ReceiptStatus.READ));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(receipt, response.getBody());
    }
}
