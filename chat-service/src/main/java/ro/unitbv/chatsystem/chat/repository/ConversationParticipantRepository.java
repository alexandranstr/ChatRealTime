package ro.unitbv.chatsystem.chat.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.unitbv.chatsystem.chat.entity.ConversationParticipant;

import java.util.List;
import java.util.UUID;

public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, UUID> {

    List<ConversationParticipant> findByUserId(UUID userId);

    List<ConversationParticipant> findByConversation_Id(UUID conversationId);

    boolean existsByConversation_IdAndUserId(UUID conversationId, UUID userId);
}