package ro.unitbv.chatsystem.chat.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ro.unitbv.chatsystem.chat.dto.request.CreateConversationRequest;
import ro.unitbv.chatsystem.chat.dto.response.ConversationResponse;
import ro.unitbv.chatsystem.chat.entity.enums.ConversationType;
import ro.unitbv.chatsystem.chat.service.ConversationService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationControllerTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final ConversationResponse CONVERSATION = new ConversationResponse(
            UUID.randomUUID(), ConversationType.DIRECT, null, USER_ID, Instant.now(), List.of());

    @Mock
    private ConversationService conversationService;

    @InjectMocks
    private ConversationController conversationController;

    @Test
    void createConversationReturnsCreatedConversation() {
        CreateConversationRequest request =
                new CreateConversationRequest(ConversationType.DIRECT, null, List.of(UUID.randomUUID()));
        when(conversationService.createConversation(USER_ID, request)).thenReturn(CONVERSATION);

        ResponseEntity<ConversationResponse> response =
                conversationController.createConversation(USER_ID, request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(CONVERSATION, response.getBody());
    }

    @Test
    void getUserConversationsReturnsConversationsOfUser() {
        when(conversationService.getUserConversations(USER_ID)).thenReturn(List.of(CONVERSATION));

        ResponseEntity<List<ConversationResponse>> response =
                conversationController.getUserConversations(USER_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(CONVERSATION), response.getBody());
    }
}
