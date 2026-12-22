package cz.auderis.flockweave.identity.enrollment;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fw_decision")
class EnrollmentDecision {
    @Id
    private UUID id;
    @Column(nullable = false, updatable = false)
    private UUID enrollmentId;
    @Column(nullable = false, updatable = false)
    private UUID researcherId;
    @Column(nullable = false, updatable = false)
    private UUID projectId;
    @Column(nullable = false, updatable = false)
    private String actor;
    @Column(nullable = false, updatable = false, length = 3)
    private String actionCode;
    @Column(nullable = false, updatable = false)
    private Instant decidedAt;

    /** For Hibernate. */
    protected EnrollmentDecision() {
    }

    EnrollmentDecision(Enrollment target, String actor, String actionCode, Instant instant) {
        id = UUID.randomUUID();
        enrollmentId = target.id();
        researcherId = target.researcher();
        projectId = target.project();
        this.actor = actor;
        this.actionCode = actionCode;
        decidedAt = instant;
    }
}
