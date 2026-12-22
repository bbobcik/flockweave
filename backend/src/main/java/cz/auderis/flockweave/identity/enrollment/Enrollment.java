package cz.auderis.flockweave.identity.enrollment;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "fw_enrollment")
class Enrollment {
    @Id
    private UUID id;
    private String label;
    private Instant expiresAt;
    private @Nullable String proof;
    private @Nullable Instant approvedAt;
    private @Nullable UUID researcherId;
    private @Nullable UUID projectId;
    private @Nullable String credential;
    private @Nullable Instant createdAt;
    private @Nullable Instant revokedAt;
    @Version
    private @Nullable Long version;

    /** For Hibernate. */
    protected Enrollment() {
    }

    Enrollment(String label, String proof, Instant now) {
        this.id = UUID.randomUUID();
        this.label = label;
        this.proof = proof;
        expiresAt = now.plusSeconds(600);
    }

    void approve(UUID project, UUID researcher, Instant now) {
        if (approvedAt != null || !now.isBefore(expiresAt)) {
            throw new IllegalStateException("Pairing unavailable");
        }
        projectId = project;
        researcherId = researcher;
        approvedAt = now;
    }

    void redeem(String digest, String tokenDigest, Instant now) {
        if (approvedAt == null || !digest.equals(proof) || !now.isBefore(expiresAt)) {
            throw new IllegalStateException("Pairing unavailable");
        }
        proof = null;
        credential = tokenDigest;
        createdAt = now;
    }

    void revoke(Instant now) {
        if (approvedAt == null) {
            throw new IllegalStateException("No session");
        }
        if (revokedAt == null) {
            revokedAt = now;
            proof = null;
            credential = null;
        }
    }

    boolean active() {
        return credential != null;
    }

    boolean revoked() {
        return revokedAt != null;
    }

    UUID id() {
        return id;
    }

    EnrollmentService.Pending pending() {
        return new EnrollmentService.Pending(id, label, expiresAt);
    }

    EnrollmentService.Session session() {
        return new EnrollmentService.Session(id, label, project(), researcher(), Objects.requireNonNull(createdAt),
                revokedAt != null);
    }

    UUID project() {
        return Objects.requireNonNull(projectId);
    }

    UUID researcher() {
        return Objects.requireNonNull(researcherId);
    }
}
