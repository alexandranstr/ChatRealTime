package ro.unitbv.chatsystem.chat.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ro.unitbv.chatsystem.chat.dto.request.SendMessageRequest;
import ro.unitbv.chatsystem.chat.dto.response.MessageResponse;
import ro.unitbv.chatsystem.chat.dto.response.MessageReceiptResponse;
import ro.unitbv.chatsystem.chat.entity.Conversation;
import ro.unitbv.chatsystem.chat.entity.ConversationParticipant;
import ro.unitbv.chatsystem.chat.entity.Message;
import ro.unitbv.chatsystem.chat.entity.MessageReceipt;
import ro.unitbv.chatsystem.chat.entity.enums.ParticipantRole;
import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;
import ro.unitbv.chatsystem.chat.exception.BadRequestException;
import ro.unitbv.chatsystem.chat.exception.ForbiddenException;
import ro.unitbv.chatsystem.chat.exception.NotFoundException;
import ro.unitbv.chatsystem.chat.repository.ConversationRepository;
import ro.unitbv.chatsystem.chat.repository.ConversationParticipantRepository;
import ro.unitbv.chatsystem.chat.repository.MessageRepository;
import ro.unitbv.chatsystem.chat.repository.MessageReceiptRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock
    private ConversationService conversationService;

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ConversationParticipantRepository participantRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private MessageReceiptRepository receiptRepository;

    @InjectMocks
    private MessageService messageService;

    private UUID conversationId;
    private UUID senderId;
    private UUID recipientId;
    private UUID messageId;
    private UUID clientMessageId;

    private Conversation conversation;

    @BeforeEach
    void setUp() {

        conversationId = UUID.randomUUID();
        senderId = UUID.randomUUID();
        recipientId = UUID.randomUUID();
        messageId = UUID.randomUUID();
        clientMessageId = UUID.randomUUID();

        conversation = mock(Conversation.class);
    }

    @Test
    void sendMessageSuccessfully() {

        SendMessageRequest request =
                new SendMessageRequest(
                        clientMessageId,
                        "Hello!"
                );

        when(conversation.getId()).thenReturn(conversationId);

        when(messageRepository
                .findBySenderIdAndClientMessageId(
                        senderId, clientMessageId
                ))
                .thenReturn(Optional.empty());

        when(conversationRepository.findById(conversationId))
                .thenReturn(Optional.of(conversation));

        when(messageRepository.save(any(Message.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ConversationParticipant owner =
                new ConversationParticipant(
                        conversation,
                        senderId,
                        ParticipantRole.OWNER
                );

        ConversationParticipant member =
                new ConversationParticipant(
                        conversation,
                        recipientId,
                        ParticipantRole.MEMBER
                );

        when(participantRepository
                .findByConversation_Id(conversationId))
                .thenReturn(List.of(owner, member));

        when(receiptRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MessageResponse response =
                messageService.sendMessage(
                        conversationId,
                        senderId,
                        request
                );

        assertNotNull(response);
        assertEquals("Hello!", response.content());
        assertEquals(senderId, response.senderId());
        assertEquals(conversationId, response.conversationId());
        assertEquals(clientMessageId, response.clientMessageId());
        assertEquals(2, response.receipts().size());

        assertTrue(response.receipts().stream()
                .allMatch(receipt ->
                        receipt.status() == ReceiptStatus.SENT));

        assertTrue(response.receipts().stream()
                .anyMatch(receipt ->
                        receipt.userId().equals(senderId)));

        assertTrue(response.receipts().stream()
                .anyMatch(receipt ->
                        receipt.userId().equals(recipientId)));

        verify(conversationService)
                .validateParticipant(conversationId, senderId);

        verify(messageRepository).save(any(Message.class));
        verify(receiptRepository).saveAll(anyList());
    }

    @Test
    void sendMessageReturnsExistingMessage() {

        Message existingMessage = mock(Message.class);

        when(conversation.getId()).thenReturn(conversationId);
        when(existingMessage.getId()).thenReturn(messageId);
        when(existingMessage.getConversation()).thenReturn(conversation);
        when(existingMessage.getContent()).thenReturn("Hello!");

        when(messageRepository
                .findBySenderIdAndClientMessageId(
                        senderId, clientMessageId
                ))
                .thenReturn(Optional.of(existingMessage));

        when(receiptRepository.findByMessage_Id(messageId))
                .thenReturn(List.of());

        SendMessageRequest request =
                new SendMessageRequest(
                        clientMessageId,
                        "Hello!"
                );

        MessageResponse response =
                messageService.sendMessage(
                        conversationId,
                        senderId,
                        request
                );

        assertEquals(messageId, response.id());
        assertEquals("Hello!", response.content());

        verify(messageRepository, never())
                .save(any(Message.class));

        verify(receiptRepository, never())
                .saveAll(anyList());

        verifyNoInteractions(
                conversationRepository,
                participantRepository
        );
    }

    @Test
    void sendMessageWithClientIdUsedInAnotherConversation() {

        Message existingMessage = mock(Message.class);

        Conversation anotherConversation =
                mock(Conversation.class);

        when(anotherConversation.getId())
                .thenReturn(UUID.randomUUID());

        when(existingMessage.getConversation())
                .thenReturn(anotherConversation);

        when(messageRepository
                .findBySenderIdAndClientMessageId(
                        senderId, clientMessageId
                ))
                .thenReturn(Optional.of(existingMessage));

        SendMessageRequest request =
                new SendMessageRequest(
                        clientMessageId,
                        "Hello!"
                );

        assertThrows(BadRequestException.class, () ->
                messageService.sendMessage(
                        conversationId, senderId, request
                ));

        verify(messageRepository, never())
                .save(any(Message.class));
    }

    @Test
    void sendMessageWithInvalidDataThrowsException() {

        SendMessageRequest validRequest =
                new SendMessageRequest(
                        clientMessageId, "Hello!"
                );

        assertThrows(BadRequestException.class, () ->
                messageService.sendMessage(
                        null, senderId, validRequest
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.sendMessage(
                        conversationId, null, validRequest
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.sendMessage(
                        conversationId, senderId, null
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.sendMessage(
                        conversationId,
                        senderId,
                        new SendMessageRequest(null, "Hello!")
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.sendMessage(
                        conversationId,
                        senderId,
                        new SendMessageRequest(clientMessageId, null)
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.sendMessage(
                        conversationId,
                        senderId,
                        new SendMessageRequest(clientMessageId, "   ")
                ));

        verifyNoInteractions(
                conversationService,
                messageRepository,
                receiptRepository
        );
    }

    @Test
    void sendMessageWhenUserIsNotParticipant() {

        doThrow(new ForbiddenException("Access denied"))
                .when(conversationService)
                .validateParticipant(conversationId, senderId);

        SendMessageRequest request =
                new SendMessageRequest(
                        clientMessageId,
                        "Hello!"
                );

        assertThrows(ForbiddenException.class, () ->
                messageService.sendMessage(
                        conversationId, senderId, request
                ));

        verifyNoInteractions(
                messageRepository,
                receiptRepository
        );
    }

    @Test
    void sendMessageWhenConversationDoesNotExist() {

        when(messageRepository
                .findBySenderIdAndClientMessageId(
                        senderId, clientMessageId
                ))
                .thenReturn(Optional.empty());

        when(conversationRepository.findById(conversationId))
                .thenReturn(Optional.empty());

        SendMessageRequest request =
                new SendMessageRequest(
                        clientMessageId,
                        "Hello!"
                );

        assertThrows(NotFoundException.class, () ->
                messageService.sendMessage(
                        conversationId, senderId, request
                ));
    }

    @Test
    void getConversationMessagesSuccessfully() {

        Message firstMessage = mock(Message.class);
        Message secondMessage = mock(Message.class);

        UUID secondMessageId = UUID.randomUUID();

        when(conversation.getId()).thenReturn(conversationId);

        when(firstMessage.getId()).thenReturn(messageId);
        when(firstMessage.getConversation()).thenReturn(conversation);
        when(firstMessage.getContent()).thenReturn("First");

        when(secondMessage.getId()).thenReturn(secondMessageId);
        when(secondMessage.getConversation()).thenReturn(conversation);
        when(secondMessage.getContent()).thenReturn("Second");

        when(messageRepository
                .findByConversation_IdOrderByCreatedAtAsc(
                        conversationId
                ))
                .thenReturn(List.of(firstMessage, secondMessage));

        when(receiptRepository.findByMessage_Id(messageId))
                .thenReturn(List.of());

        when(receiptRepository.findByMessage_Id(secondMessageId))
                .thenReturn(List.of());

        List<MessageResponse> responses =
                messageService.getConversationMessages(
                        conversationId, senderId
                );

        assertEquals(2, responses.size());
        assertEquals("First", responses.get(0).content());
        assertEquals("Second", responses.get(1).content());

        verify(conversationService)
                .validateParticipant(conversationId, senderId);
    }

    @Test
    void getConversationMessagesReturnsEmptyList() {

        when(messageRepository
                .findByConversation_IdOrderByCreatedAtAsc(
                        conversationId
                ))
                .thenReturn(List.of());

        List<MessageResponse> responses =
                messageService.getConversationMessages(
                        conversationId, senderId
                );

        assertTrue(responses.isEmpty());
    }

    @Test
    void getConversationMessagesWhenUserIsNotParticipant() {

        doThrow(new ForbiddenException("Access denied"))
                .when(conversationService)
                .validateParticipant(conversationId, senderId);

        assertThrows(ForbiddenException.class, () ->
                messageService.getConversationMessages(
                        conversationId, senderId
                ));

        verifyNoInteractions(messageRepository);
    }

    @Test
    void updateReceiptStatusToDelivered() {

        MessageReceipt receipt =
                prepareReceipt(ReceiptStatus.SENT);

        when(receiptRepository.saveAndFlush(receipt))
                .thenReturn(receipt);

        MessageReceiptResponse response =
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.DELIVERED
                );

        assertEquals(ReceiptStatus.DELIVERED, response.status());
        assertEquals(recipientId, response.userId());
        assertEquals(messageId, response.messageId());

        verify(receiptRepository).saveAndFlush(receipt);
    }

    @Test
    void updateReceiptStatusToRead() {

        MessageReceipt receipt =
                prepareReceipt(ReceiptStatus.DELIVERED);

        when(receiptRepository.saveAndFlush(receipt))
                .thenReturn(receipt);

        MessageReceiptResponse response =
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.READ
                );

        assertEquals(ReceiptStatus.READ, response.status());

        verify(receiptRepository).saveAndFlush(receipt);
    }

    @Test
    void updateReceiptDirectlyFromSentToRead() {

        MessageReceipt receipt =
                prepareReceipt(ReceiptStatus.SENT);

        when(receiptRepository.saveAndFlush(receipt))
                .thenReturn(receipt);

        MessageReceiptResponse response =
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.READ
                );

        assertEquals(ReceiptStatus.READ, response.status());
    }

    @Test
    void updateReceiptWithSameStatusDoesNotSaveAgain() {

        prepareReceipt(ReceiptStatus.READ);

        MessageReceiptResponse response =
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.READ
                );

        assertEquals(ReceiptStatus.READ, response.status());

        verify(receiptRepository, never())
                .saveAndFlush(any(MessageReceipt.class));
    }

    @Test
    void updateReceiptStatusCannotMoveBackwards() {

        prepareReceipt(ReceiptStatus.READ);

        assertThrows(BadRequestException.class, () ->
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.DELIVERED
                ));

        verify(receiptRepository, never())
                .saveAndFlush(any(MessageReceipt.class));
    }

    @Test
    void updateReceiptWithInvalidDataThrowsException() {

        assertThrows(BadRequestException.class, () ->
                messageService.updateReceiptStatus(
                        null, recipientId, ReceiptStatus.READ
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.updateReceiptStatus(
                        messageId, null, ReceiptStatus.READ
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.updateReceiptStatus(
                        messageId, recipientId, null
                ));

        assertThrows(BadRequestException.class, () ->
                messageService.updateReceiptStatus(
                        messageId, recipientId, ReceiptStatus.SENT
                ));

        verifyNoInteractions(
                messageRepository,
                receiptRepository
        );
    }

    @Test
    void updateReceiptWhenMessageDoesNotExist() {

        when(messageRepository.findById(messageId))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () ->
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.READ
                ));

        verifyNoInteractions(receiptRepository);
    }

    @Test
    void updateReceiptWhenReceiptDoesNotExist() {

        Message message = mock(Message.class);

        when(conversation.getId()).thenReturn(conversationId);
        when(message.getConversation()).thenReturn(conversation);

        when(messageRepository.findById(messageId))
                .thenReturn(Optional.of(message));

        when(receiptRepository
                .findByMessage_IdAndUserId(messageId, recipientId))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () ->
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.READ
                ));
    }

    @Test
    void updateReceiptWhenUserIsNotParticipant() {

        Message message = mock(Message.class);

        when(conversation.getId()).thenReturn(conversationId);
        when(message.getConversation()).thenReturn(conversation);

        when(messageRepository.findById(messageId))
                .thenReturn(Optional.of(message));

        doThrow(new ForbiddenException("Access denied"))
                .when(conversationService)
                .validateParticipant(conversationId, recipientId);

        assertThrows(ForbiddenException.class, () ->
                messageService.updateReceiptStatus(
                        messageId,
                        recipientId,
                        ReceiptStatus.READ
                ));

        verifyNoInteractions(receiptRepository);
    }

    private MessageReceipt prepareReceipt(ReceiptStatus status) {

        Message message = mock(Message.class);

        when(conversation.getId()).thenReturn(conversationId);
        when(message.getConversation()).thenReturn(conversation);

        lenient().when(message.getId()).thenReturn(messageId);

        MessageReceipt receipt =
                new MessageReceipt(message, recipientId);

        receipt.setStatus(status);

        when(messageRepository.findById(messageId))
                .thenReturn(Optional.of(message));

        when(receiptRepository
                .findByMessage_IdAndUserId(messageId, recipientId))
                .thenReturn(Optional.of(receipt));

        return receipt;
    }
}