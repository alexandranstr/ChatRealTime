package ro.unitbv.chatsystem.chat.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.unitbv.chatsystem.chat.entity.Conversation;

import java.util.UUID;

public interface ConversationRepository
        extends JpaRepository<Conversation, UUID> {
}