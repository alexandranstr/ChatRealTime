package ro.unitbv.chatsystem.chat.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.unitbv.chatsystem.chat.dto.request.SendMessageRequest;
import ro.unitbv.chatsystem.chat.dto.response.MessageResponse;
import ro.unitbv.chatsystem.chat.dto.response.MessageReceiptResponse;
import ro.unitbv.chatsystem.chat.entity.Conversation;
import ro.unitbv.chatsystem.chat.entity.ConversationParticipant;
import ro.unitbv.chatsystem.chat.entity.Message;
import ro.unitbv.chatsystem.chat.entity.MessageReceipt;
import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;
import ro.unitbv.chatsystem.chat.exception.BadRequestException;
import ro.unitbv.chatsystem.chat.exception.NotFoundException;
import ro.unitbv.chatsystem.chat.repository.ConversationRepository;
import ro.unitbv.chatsystem.chat.repository.ConversationParticipantRepository;
import ro.unitbv.chatsystem.chat.repository.MessageRepository;
import ro.unitbv.chatsystem.chat.repository.MessageReceiptRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MessageService {

    private final ConversationService conversationService;
    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final MessageRepository messageRepository;
    private final MessageReceiptRepository receiptRepository;

    public MessageService(
            ConversationService conversationService,
            ConversationRepository conversationRepository,
            ConversationParticipantRepository participantRepository,
            MessageRepository messageRepository,
            MessageReceiptRepository receiptRepository) {

        this.conversationService = conversationService;
        this.conversationRepository = conversationRepository;
        this.participantRepository = participantRepository;
        this.messageRepository = messageRepository;
        this.receiptRepository = receiptRepository;
    }

    @Transactional
    public MessageResponse sendMessage(
            UUID conversationId,
            UUID senderId,
            SendMessageRequest request) {

        if (conversationId == null || senderId == null
                || request == null
                || request.clientMessageId() == null
                || request.content() == null
                || request.content().isBlank()) {

            throw new BadRequestException("Invalid message data");
        }

        conversationService.validateParticipant(
                conversationId,
                senderId
        );

        Optional<Message> existingMessage =
                messageRepository.findBySenderIdAndClientMessageId(
                        senderId,
                        request.clientMessageId()
                );

        if (existingMessage.isPresent()) {

            Message message = existingMessage.get();

            if (!message.getConversation().getId()
                    .equals(conversationId)) {

                throw new BadRequestException(
                        "Client message ID is already used in another conversation"
                );
            }

            return toResponse(
                    message,
                    receiptRepository.findByMessage_Id(message.getId())
            );
        }

        Conversation conversation = conversationRepository
                .findById(conversationId)
                .orElseThrow(() -> new NotFoundException(
                        "Conversation not found"
                ));

        Message message = new Message(
                conversation,
                senderId,
                request.clientMessageId(),
                request.content()
        );

        message = messageRepository.save(message);

        List<ConversationParticipant> participants =
                participantRepository.findByConversation_Id(
                        conversationId
                );

        List<MessageReceipt> receipts = new ArrayList<>();

        for (ConversationParticipant participant : participants) {

            MessageReceipt receipt = new MessageReceipt(
                    message,
                    participant.getUserId()
            );

            receipts.add(receipt);
        }

        receipts = receiptRepository.saveAll(receipts);

        return toResponse(message, receipts);
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getConversationMessages(
            UUID conversationId,
            UUID userId) {

        conversationService.validateParticipant(
                conversationId,
                userId
        );

        return messageRepository
                .findByConversation_IdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(message -> toResponse(
                        message,
                        receiptRepository.findByMessage_Id(message.getId())
                ))
                .toList();
    }

    @Transactional
    public MessageReceiptResponse updateReceiptStatus(
            UUID messageId,
            UUID userId,
            ReceiptStatus status) {

        if (messageId == null || userId == null
                || status == null
                || status == ReceiptStatus.SENT) {

            throw new BadRequestException(
                    "Receipt status must be DELIVERED or READ"
            );
        }

        Message message = messageRepository
                .findById(messageId)
                .orElseThrow(() -> new NotFoundException(
                        "Message not found"
                ));

        conversationService.validateParticipant(
                message.getConversation().getId(),
                userId
        );

        MessageReceipt receipt = receiptRepository
                .findByMessage_IdAndUserId(messageId, userId)
                .orElseThrow(() -> new NotFoundException(
                        "Message receipt not found"
                ));

        if (receipt.getStatus() == status) {
            return toReceiptResponse(receipt);
        }

        if (receipt.getStatus() == ReceiptStatus.READ
                && status == ReceiptStatus.DELIVERED) {

            throw new BadRequestException(
                    "Receipt status cannot move backwards"
            );
        }

        receipt.setStatus(status);

        receipt = receiptRepository.saveAndFlush(receipt);

        return toReceiptResponse(receipt);
    }

    private MessageResponse toResponse(
            Message message,
            List<MessageReceipt> receipts) {

        List<MessageReceiptResponse> receiptResponses =
                receipts.stream()
                        .map(this::toReceiptResponse)
                        .toList();

        return new MessageResponse(
                message.getId(),
                message.getConversation().getId(),
                message.getSenderId(),
                message.getClientMessageId(),
                message.getContent(),
                message.getCreatedAt(),
                receiptResponses
        );
    }

    private MessageReceiptResponse toReceiptResponse(
            MessageReceipt receipt) {

        return new MessageReceiptResponse(
                receipt.getMessage().getId(),
                receipt.getUserId(),
                receipt.getStatus(),
                receipt.getUpdatedAt()
        );
    }
}