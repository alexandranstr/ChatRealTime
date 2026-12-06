package ro.unitbv.chatsystem.chat.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.unitbv.chatsystem.chat.dto.request.CreateConversationRequest;
import ro.unitbv.chatsystem.chat.dto.response.ConversationResponse;
import ro.unitbv.chatsystem.chat.dto.response.ParticipantResponse;
import ro.unitbv.chatsystem.chat.entity.Conversation;
import ro.unitbv.chatsystem.chat.entity.ConversationParticipant;
import ro.unitbv.chatsystem.chat.entity.enums.ConversationType;
import ro.unitbv.chatsystem.chat.entity.enums.ParticipantRole;
import ro.unitbv.chatsystem.chat.exception.BadRequestException;
import ro.unitbv.chatsystem.chat.exception.ForbiddenException;
import ro.unitbv.chatsystem.chat.exception.NotFoundException;
import ro.unitbv.chatsystem.chat.repository.ConversationRepository;
import ro.unitbv.chatsystem.chat.repository.ConversationParticipantRepository;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;

    public ConversationService(
            ConversationRepository conversationRepository,
            ConversationParticipantRepository participantRepository) {

        this.conversationRepository = conversationRepository;
        this.participantRepository = participantRepository;
    }

    @Transactional
    public ConversationResponse createConversation(
            UUID creatorId,
            CreateConversationRequest request) {

        if (creatorId == null || request == null
                || request.type() == null
                || request.participantIds() == null) {
            throw new BadRequestException(
                    "Invalid conversation data"
            );
        }

        Set<UUID> participantIds =
                new LinkedHashSet<>(request.participantIds());

        if (participantIds.contains(null)) {
            throw new BadRequestException(
                    "Participant ID cannot be null"
            );
        }

        participantIds.add(creatorId);

        if (request.type() == ConversationType.DIRECT
                && participantIds.size() != 2) {

            throw new BadRequestException(
                    "A direct conversation must have exactly two participants"
            );
        }

        if (request.type() == ConversationType.GROUP) {

            if (participantIds.size() < 3) {
                throw new BadRequestException(
                        "A group conversation must have at least three participants"
                );
            }

            if (request.name() == null
                    || request.name().isBlank()) {

                throw new BadRequestException(
                        "A group conversation must have a name"
                );
            }
        }

        String name = request.type() == ConversationType.GROUP
                ? request.name().trim()
                : null;

        Conversation conversation = new Conversation(
                request.type(),
                name,
                creatorId
        );

        conversation = conversationRepository.save(conversation);

        List<ConversationParticipant> participants =
                new ArrayList<>();

        for (UUID participantId : participantIds) {

            ParticipantRole role = participantId.equals(creatorId)
                    ? ParticipantRole.OWNER
                    : ParticipantRole.MEMBER;

            ConversationParticipant participant =
                    new ConversationParticipant(
                            conversation,
                            participantId,
                            role
                    );

            participants.add(participant);
        }

        participants = participantRepository.saveAll(participants);

        return toResponse(conversation, participants);
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> getUserConversations(
            UUID userId) {

        return participantRepository.findByUserId(userId)
                .stream()
                .map(ConversationParticipant::getConversation)
                .map(conversation -> toResponse(
                        conversation,
                        participantRepository.findByConversation_Id(
                                conversation.getId()
                        )
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public void validateParticipant(
            UUID conversationId,
            UUID userId) {

        if (!conversationRepository.existsById(conversationId)) {

            throw new NotFoundException(
                    "Conversation not found"
            );
        }

        if (!participantRepository
                .existsByConversation_IdAndUserId(
                        conversationId,
                        userId
                )) {

            throw new ForbiddenException(
                    "User is not a participant in this conversation"
            );
        }
    }

    private ConversationResponse toResponse(
            Conversation conversation,
            List<ConversationParticipant> participants) {

        List<ParticipantResponse> participantResponses =
                participants.stream()
                        .map(participant -> new ParticipantResponse(
                                participant.getUserId(),
                                participant.getRole(),
                                participant.getJoinedAt()
                        ))
                        .toList();

        return new ConversationResponse(
                conversation.getId(),
                conversation.getType(),
                conversation.getTitle(),
                conversation.getCreatedBy(),
                conversation.getCreatedAt(),
                participantResponses
        );
    }
}