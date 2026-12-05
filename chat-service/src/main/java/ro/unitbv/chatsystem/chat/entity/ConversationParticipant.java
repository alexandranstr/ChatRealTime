package ro.unitbv.chatsystem.chat.entity;

import java.util.UUID;
import java.time.Instant;

import jakarta.persistence.*;
import ro.unitbv.chatsystem.chat.entity.enums.ParticipantRole;

@Entity
@Table(
        name = "conversation_participants",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {
                        "conversation_id", "user_id"
                })
        }
)

public class ConversationParticipant {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ParticipantRole participantRole;

    @Column(nullable = false, updatable = false)
    private Instant joinedAt;

    public ConversationParticipant() {

    }

    public ConversationParticipant(Conversation conversation, UUID id,
                                   ParticipantRole role)
    {
        this.conversation = conversation;
        this.userId = id;
        this.participantRole = role;
    }

    @PrePersist
    protected void onCreate() {
        this.joinedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public UUID getUserId() {
        return userId;
    }

    public ParticipantRole getRole() {
        return participantRole;
    }

    public void setRole(ParticipantRole role) {
        this.participantRole = role;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }
}
