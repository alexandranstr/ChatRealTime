package ro.unitbv.chatsystem.chat.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.unitbv.chatsystem.chat.entity.Message;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    Optional<Message> findBySenderIdAndClientMessageId(
            UUID senderId, UUID clientMessageId);

    List<Message> findByConversation_IdOrderByCreatedAtAsc(UUID conversationId);
}