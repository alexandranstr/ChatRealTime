package ro.unitbv.chatsystem.chat.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ro.unitbv.chatsystem.chat.dto.request.CreateConversationRequest;
import ro.unitbv.chatsystem.chat.dto.response.ConversationResponse;
import ro.unitbv.chatsystem.chat.entity.Conversation;
import ro.unitbv.chatsystem.chat.entity.ConversationParticipant;
import ro.unitbv.chatsystem.chat.entity.enums.ConversationType;
import ro.unitbv.chatsystem.chat.entity.enums.ParticipantRole;
import ro.unitbv.chatsystem.chat.exception.BadRequestException;
import ro.unitbv.chatsystem.chat.exception.ForbiddenException;
import ro.unitbv.chatsystem.chat.exception.NotFoundException;
import ro.unitbv.chatsystem.chat.repository.ConversationRepository;
import ro.unitbv.chatsystem.chat.repository.ConversationParticipantRepository;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ConversationParticipantRepository participantRepository;

    @InjectMocks
    private ConversationService conversationService;

    private UUID creatorId;
    private UUID memberId;
    private UUID thirdUserId;
    private UUID conversationId;

    @BeforeEach
    void setUp() {
        creatorId = UUID.randomUUID();
        memberId = UUID.randomUUID();
        thirdUserId = UUID.randomUUID();
        conversationId = UUID.randomUUID();
    }

    @Test
    void createDirectConversationSuccessfully() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.DIRECT,
                        null,
                        List.of(memberId)
                );

        when(conversationRepository.save(any(Conversation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(participantRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ConversationResponse response =
                conversationService.createConversation(
                        creatorId, request
                );

        assertNotNull(response);
        assertEquals(ConversationType.DIRECT, response.type());
        assertEquals(creatorId, response.createdBy());
        assertNull(response.name());
        assertEquals(2, response.participants().size());

        assertTrue(response.participants().stream()
                .anyMatch(participant ->
                        participant.userId().equals(creatorId)
                                && participant.role() == ParticipantRole.OWNER));

        assertTrue(response.participants().stream()
                .anyMatch(participant ->
                        participant.userId().equals(memberId)
                                && participant.role() == ParticipantRole.MEMBER));

        verify(conversationRepository).save(any(Conversation.class));
        verify(participantRepository).saveAll(anyList());
    }

    @Test
    void createGroupConversationSuccessfully() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.GROUP,
                        "  Faculty Group  ",
                        List.of(memberId, thirdUserId)
                );

        when(conversationRepository.save(any(Conversation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(participantRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ConversationResponse response =
                conversationService.createConversation(
                        creatorId, request
                );

        assertEquals(ConversationType.GROUP, response.type());
        assertEquals("Faculty Group", response.name());
        assertEquals(3, response.participants().size());

        assertEquals(1L, response.participants().stream()
                .filter(p -> p.role() == ParticipantRole.OWNER)
                .count());
    }

    @Test
    void createConversationRemovesDuplicateParticipants() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.DIRECT,
                        null,
                        List.of(memberId, memberId, creatorId)
                );

        when(conversationRepository.save(any(Conversation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(participantRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ConversationResponse response =
                conversationService.createConversation(
                        creatorId, request
                );

        assertEquals(2, response.participants().size());
    }

    @Test
    void createDirectConversationWithInvalidParticipantsThrowsException() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.DIRECT,
                        null,
                        List.of(memberId, thirdUserId)
                );

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId, request
                ));

        verifyNoInteractions(
                conversationRepository,
                participantRepository
        );
    }

    @Test
    void createGroupWithTooFewParticipantsThrowsException() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.GROUP,
                        "Group",
                        List.of(memberId)
                );

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId, request
                ));

        verifyNoInteractions(
                conversationRepository,
                participantRepository
        );
    }

    @Test
    void createGroupWithoutNameThrowsException() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.GROUP,
                        null,
                        List.of(memberId, thirdUserId)
                );

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId, request
                ));
    }

    @Test
    void createGroupWithBlankNameThrowsException() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.GROUP,
                        "   ",
                        List.of(memberId, thirdUserId)
                );

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId, request
                ));
    }

    @Test
    void createConversationWithNullParticipantThrowsException() {

        CreateConversationRequest request =
                new CreateConversationRequest(
                        ConversationType.DIRECT,
                        null,
                        Arrays.asList(memberId, null)
                );

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId, request
                ));
    }

    @Test
    void createConversationWithInvalidDataThrowsException() {

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId, null
                ));

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        null,
                        new CreateConversationRequest(
                                ConversationType.DIRECT,
                                null,
                                List.of(memberId)
                        )
                ));

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId,
                        new CreateConversationRequest(
                                null, null, List.of(memberId)
                        )
                ));

        assertThrows(BadRequestException.class, () ->
                conversationService.createConversation(
                        creatorId,
                        new CreateConversationRequest(
                                ConversationType.DIRECT,
                                null,
                                null
                        )
                ));
    }

    @Test
    void getUserConversationsSuccessfully() {

        Conversation conversation = mock(Conversation.class);

        when(conversation.getId()).thenReturn(conversationId);
        when(conversation.getType()).thenReturn(ConversationType.DIRECT);

        ConversationParticipant owner =
                new ConversationParticipant(
                        conversation,
                        creatorId,
                        ParticipantRole.OWNER
                );

        ConversationParticipant member =
                new ConversationParticipant(
                        conversation,
                        memberId,
                        ParticipantRole.MEMBER
                );

        when(participantRepository.findByUserId(creatorId))
                .thenReturn(List.of(owner));

        when(participantRepository.findByConversation_Id(conversationId))
                .thenReturn(List.of(owner, member));

        List<ConversationResponse> responses =
                conversationService.getUserConversations(creatorId);

        assertEquals(1, responses.size());
        assertEquals(conversationId, responses.get(0).id());
        assertEquals(2, responses.get(0).participants().size());
    }

    @Test
    void getUserConversationsReturnsEmptyList() {

        when(participantRepository.findByUserId(creatorId))
                .thenReturn(List.of());

        List<ConversationResponse> responses =
                conversationService.getUserConversations(creatorId);

        assertTrue(responses.isEmpty());
    }

    @Test
    void validateParticipantSuccessfully() {

        when(conversationRepository.existsById(conversationId))
                .thenReturn(true);

        when(participantRepository
                .existsByConversation_IdAndUserId(
                        conversationId, creatorId
                ))
                .thenReturn(true);

        assertDoesNotThrow(() ->
                conversationService.validateParticipant(
                        conversationId, creatorId
                ));
    }

    @Test
    void validateParticipantWhenConversationDoesNotExist() {

        when(conversationRepository.existsById(conversationId))
                .thenReturn(false);

        assertThrows(NotFoundException.class, () ->
                conversationService.validateParticipant(
                        conversationId, creatorId
                ));

        verifyNoInteractions(participantRepository);
    }

    @Test
    void validateParticipantWhenUserIsNotMember() {

        when(conversationRepository.existsById(conversationId))
                .thenReturn(true);

        when(participantRepository
                .existsByConversation_IdAndUserId(
                        conversationId, creatorId
                ))
                .thenReturn(false);

        assertThrows(ForbiddenException.class, () ->
                conversationService.validateParticipant(
                        conversationId, creatorId
                ));
    }
}