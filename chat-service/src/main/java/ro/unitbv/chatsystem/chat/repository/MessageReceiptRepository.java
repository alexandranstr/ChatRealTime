package ro.unitbv.chatsystem.chat.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.unitbv.chatsystem.chat.entity.MessageReceipt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageReceiptRepository extends JpaRepository<MessageReceipt, UUID> {

    Optional<MessageReceipt> findByMessage_IdAndUserId(UUID messageId, UUID userId);

    List<MessageReceipt> findByMessage_Id(UUID messageId);
}