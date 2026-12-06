package ro.unitbv.chatsystem.chat.entity;

import jakarta.persistence.*;

import java.util.UUID;
import java.time.Instant;

import ro.unitbv.chatsystem.chat.entity.enums.ReceiptStatus;

@Entity
@Table(
        name = "message_receipts",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {
                        "message_id", "user_id"
                }
                )
        }
)

public class MessageReceipt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReceiptStatus status;

    @Column(nullable = false)
    private Instant updatedAt;

    public MessageReceipt() {
    }

    public MessageReceipt(Message message, UUID userId) {
        this.message = message;
        this.userId = userId;
        this.status = ReceiptStatus.SENT;
    }

    @PrePersist
    @PreUpdate
    private void updateTimestamp() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Message getMessage() {
        return message;
    }

    public UUID getUserId() {
        return userId;
    }

    public ReceiptStatus getStatus() {
        return status;
    }

    public void setStatus(ReceiptStatus status) {
        this.status = status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
