package cz.auderis.flockweave.knowledge;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fw_artifact_version")
class ArtifactVersion {
    @Id private UUID id;
    @Column(name = "investigation_id", nullable = false) private UUID investigationId;
    @Column(name = "artifact_id", nullable = false) private UUID artifactId;
    @Column(nullable = false) private String name;
    @Column(nullable = false, length = 64) private String digest;
    @Column(nullable = false) private long size;
    private UUID authorId;
    private UUID sessionId;
    private Instant createdAt;
    protected ArtifactVersion() { }
    ArtifactVersion(UUID id, UUID investigationId, UUID artifactId, String name, String digest, long size,
            UUID authorId, UUID sessionId, Instant createdAt) {
        this.id = id;
        this.investigationId = investigationId;
        this.artifactId = artifactId;
        this.name = name;
        this.digest = digest;
        this.size = size;
        this.authorId = authorId;
        this.sessionId = sessionId;
        this.createdAt = createdAt;
    }
    UUID id() { return id; }
    UUID investigationId() { return investigationId; }
    UUID artifactId() { return artifactId; }
    String name() { return name; }
    String digest() { return digest; }
    long size() { return size; }
    UUID authorId() { return authorId; }
    UUID sessionId() { return sessionId; }
    Instant createdAt() { return createdAt; }
}
