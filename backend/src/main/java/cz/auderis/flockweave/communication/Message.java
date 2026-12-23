package cz.auderis.flockweave.communication;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

/** A durable communication visible to its participants and operator. */
public record Message(UUID id, UUID senderId, UUID recipientId, Kind kind, boolean urgent, String body,
        Instant createdAt, @Nullable Instant deliveredAt, @Nullable Instant acknowledgedAt, @Nullable UUID replyTo) { }
