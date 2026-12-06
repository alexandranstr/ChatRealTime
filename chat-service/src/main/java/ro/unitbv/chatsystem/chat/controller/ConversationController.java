package ro.unitbv.chatsystem.chat.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ro.unitbv.chatsystem.chat.dto.request.CreateConversationRequest;
import ro.unitbv.chatsystem.chat.dto.response.ConversationResponse;
import ro.unitbv.chatsystem.chat.service.ConversationService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(
            ConversationService conversationService) {

        this.conversationService = conversationService;
    }

    @PostMapping
    public ResponseEntity<ConversationResponse> createConversation(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody CreateConversationRequest request) {

        ConversationResponse response =
                conversationService.createConversation(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<ConversationResponse>> getUserConversations(
            @RequestHeader("X-User-Id") UUID userId) {

        return ResponseEntity.ok(
                conversationService.getUserConversations(userId)
        );
    }
}