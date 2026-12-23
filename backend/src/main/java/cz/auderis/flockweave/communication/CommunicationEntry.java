package cz.auderis.flockweave.communication;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fw_communication")
class CommunicationEntry {
    @Id UUID id;
    UUID projectId;
    UUID clientId;
    UUID senderId;
    UUID recipientId;
    String kind;
    boolean urgent;
    @Column(length = 10000, nullable = false)
    String body;
    Instant createdAt;
    @Nullable Instant deliveredAt;
    @Nullable Instant acknowledgedAt;
    @Nullable UUID replyTo;
    @Version @Nullable Long version;
    protected CommunicationEntry() { }
    CommunicationEntry(UUID projectId, UUID clientId, UUID senderId, UUID recipientId, Kind kind, boolean urgent,
            String body, Instant now, @Nullable UUID replyTo) {
        id = UUID.randomUUID(); this.projectId = projectId; this.clientId = clientId; this.senderId = senderId;
        this.recipientId = recipientId; this.kind = kind.name(); this.urgent = urgent; this.body = body;
        createdAt = now; this.replyTo = replyTo;
    }
    Message message() { return new Message(id, senderId, recipientId, Kind.valueOf(kind), urgent, body,
            createdAt, deliveredAt, acknowledgedAt, replyTo); }
}
