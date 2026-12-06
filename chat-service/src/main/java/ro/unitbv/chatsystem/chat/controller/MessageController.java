package ro.unitbv.chatsystem.chat.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ro.unitbv.chatsystem.chat.dto.request.SendMessageRequest;
import ro.unitbv.chatsystem.chat.dto.request.UpdateReceiptRequest;
import ro.unitbv.chatsystem.chat.dto.response.MessageResponse;
import ro.unitbv.chatsystem.chat.dto.response.MessageReceiptResponse;
import ro.unitbv.chatsystem.chat.service.MessageService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable UUID conversationId,
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody SendMessageRequest request) {

        return ResponseEntity.ok(
                messageService.sendMessage(
                        conversationId,
                        userId,
                        request
                )
        );
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<List<MessageResponse>> getConversationMessages(
            @PathVariable UUID conversationId,
            @RequestHeader("X-User-Id") UUID userId) {

        return ResponseEntity.ok(
                messageService.getConversationMessages(
                        conversationId,
                        userId
                )
        );
    }

    @PatchMapping("/messages/{messageId}/receipt")
    public ResponseEntity<MessageReceiptResponse> updateReceiptStatus(
            @PathVariable UUID messageId,
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody UpdateReceiptRequest request) {

        return ResponseEntity.ok(
                messageService.updateReceiptStatus(
                        messageId,
                        userId,
                        request.status()
                )
        );
    }
}