package ro.unitbv.chatsystem.chat.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import ro.unitbv.chatsystem.chat.dto.request.SendMessageRequest;
import ro.unitbv.chatsystem.chat.dto.request.WebSocketMessageRequest;
import ro.unitbv.chatsystem.chat.dto.request.WebSocketReceiptRequest;
import ro.unitbv.chatsystem.chat.dto.response.MessageReceiptResponse;
import ro.unitbv.chatsystem.chat.dto.response.MessageResponse;
import ro.unitbv.chatsystem.chat.entity.Conversation;
import ro.unitbv.chatsystem.chat.entity.Message;
import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;
import ro.unitbv.chatsystem.chat.exception.ForbiddenException;
import ro.unitbv.chatsystem.chat.exception.NotFoundException;
import ro.unitbv.chatsystem.chat.repository.MessageRepository;
import ro.unitbv.chatsystem.chat.service.MessageService;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatWebSocketControllerTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID CONVERSATION_ID = UUID.randomUUID();
    private static final UUID MESSAGE_ID = UUID.randomUUID();
    private static final Principal PRINCIPAL = USER_ID::toString;

    @Mock
    private MessageService messageService;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatWebSocketController controller;

    @Test
    void sendMessageSavesAndPublishesToConversationTopic() {
        UUID clientMessageId = UUID.randomUUID();
        MessageResponse saved = new MessageResponse(
                MESSAGE_ID, CONVERSATION_ID, USER_ID, clientMessageId, "Salut", Instant.now(), List.of());
        when(messageService.sendMessage(
                CONVERSATION_ID, USER_ID, new SendMessageRequest(clientMessageId, "Salut"))).thenReturn(saved);

        controller.sendMessage(new WebSocketMessageRequest(CONVERSATION_ID, clientMessageId, "Salut"), PRINCIPAL);

        verify(messagingTemplate).convertAndSend("/topic/conversations/" + CONVERSATION_ID, saved);
    }

    @Test
    void updateReceiptPublishesToReceiptsTopic() {
        MessageReceiptResponse receipt =
                new MessageReceiptResponse(MESSAGE_ID, USER_ID, ReceiptStatus.READ, Instant.now());
        Conversation conversation = mock(Conversation.class);
        Message message = mock(Message.class);
        when(conversation.getId()).thenReturn(CONVERSATION_ID);
        when(message.getConversation()).thenReturn(conversation);
        when(messageService.updateReceiptStatus(MESSAGE_ID, USER_ID, ReceiptStatus.READ)).thenReturn(receipt);
        when(messageRepository.findById(MESSAGE_ID)).thenReturn(Optional.of(message));

        controller.updateReceipt(new WebSocketReceiptRequest(MESSAGE_ID, ReceiptStatus.READ), PRINCIPAL);

        verify(messagingTemplate).convertAndSend("/topic/conversations/" + CONVERSATION_ID + "/receipts", receipt);
    }

    @Test
    void updateReceiptFailsWhenMessageDoesNotExist() {
        when(messageRepository.findById(MESSAGE_ID)).thenReturn(Optional.empty());
        WebSocketReceiptRequest request = new WebSocketReceiptRequest(MESSAGE_ID, ReceiptStatus.DELIVERED);

        assertThrows(NotFoundException.class, () -> controller.updateReceipt(request, PRINCIPAL));
        verify(messagingTemplate, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void sendMessageRejectsMissingPrincipal() {
        WebSocketMessageRequest request = new WebSocketMessageRequest(CONVERSATION_ID, UUID.randomUUID(), "Salut");

        assertThrows(ForbiddenException.class, () -> controller.sendMessage(request, null));
        verifyNoInteractions(messageService, messagingTemplate);
    }

    @Test
    void sendMessageRejectsPrincipalThatIsNotUuid() {
        WebSocketMessageRequest request = new WebSocketMessageRequest(CONVERSATION_ID, UUID.randomUUID(), "Salut");

        assertThrows(ForbiddenException.class, () -> controller.sendMessage(request, () -> "ana"));
        verifyNoInteractions(messageService, messagingTemplate);
    }
}
