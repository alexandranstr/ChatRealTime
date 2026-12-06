package ro.unitbv.chatsystem.chat.controller;

import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import ro.unitbv.chatsystem.chat.dto.request.SendMessageRequest;
import ro.unitbv.chatsystem.chat.dto.request.WebSocketMessageRequest;
import ro.unitbv.chatsystem.chat.dto.request.WebSocketReceiptRequest;
import ro.unitbv.chatsystem.chat.dto.response.MessageResponse;
import ro.unitbv.chatsystem.chat.dto.response.MessageReceiptResponse;
import ro.unitbv.chatsystem.chat.entity.Message;
import ro.unitbv.chatsystem.chat.exception.NotFoundException;
import ro.unitbv.chatsystem.chat.exception.ForbiddenException;
import ro.unitbv.chatsystem.chat.repository.MessageRepository;
import ro.unitbv.chatsystem.chat.service.MessageService;

import java.security.Principal;
import java.util.UUID;

@Controller
public class ChatWebSocketController {

    private final MessageService messageService;
    private final MessageRepository messageRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatWebSocketController(
            MessageService messageService,
            MessageRepository messageRepository,
            SimpMessagingTemplate messagingTemplate) {

        this.messageService = messageService;
        this.messageRepository = messageRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/chat.send")
    public void sendMessage(
            @Valid @Payload WebSocketMessageRequest request,
            Principal principal) {

        UUID userId = getUserId(principal);

        SendMessageRequest messageRequest =
                new SendMessageRequest(
                        request.clientMessageId(),
                        request.content()
                );

        MessageResponse response = messageService.sendMessage(
                request.conversationId(),
                userId,
                messageRequest
        );

        messagingTemplate.convertAndSend(
                "/topic/conversations/" + response.conversationId(),
                response
        );
    }

    @MessageMapping("/chat.receipt")
    public void updateReceipt(
            @Valid @Payload WebSocketReceiptRequest request,
            Principal principal) {

        UUID userId = getUserId(principal);

        MessageReceiptResponse response =
                messageService.updateReceiptStatus(
                        request.messageId(),
                        userId,
                        request.status()
                );

        Message message = messageRepository
                .findById(request.messageId())
                .orElseThrow(() ->
                        new NotFoundException("Message not found"));

        UUID conversationId =
                message.getConversation().getId();

        messagingTemplate.convertAndSend(
                "/topic/conversations/" + conversationId + "/receipts",
                response
        );
    }

    private UUID getUserId(Principal principal) {

        if (principal == null) {
            throw new ForbiddenException(
                    "Unauthenticated WebSocket user");
        }

        try {
            return UUID.fromString(principal.getName());
        } catch (IllegalArgumentException exception) {
            throw new ForbiddenException("Invalid user identity");
        }
    }
}