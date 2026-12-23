package cz.auderis.flockweave.activity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fw_presence")
class Presence {
    @Id
    UUID sessionId;
    @Column(nullable = false)
    UUID projectId;
    @Column(nullable = false)
    UUID researcherId;
    @Column(nullable = false)
    Instant lastSeenAt;
    @Column(nullable = false)
    boolean hooks;
    protected Presence() { }
    Presence(UUID sessionId, UUID projectId, UUID researcherId, Instant lastSeenAt, boolean hooks) {
        this.sessionId = sessionId;
        this.projectId = projectId;
        this.researcherId = researcherId;
        this.lastSeenAt = lastSeenAt;
        this.hooks = hooks;
    }
}
