package cz.auderis.flockweave.identity.enrollment;

import cz.auderis.flockweave.organization.ProjectService;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.UUID;

/** Issues and checks independent project-scoped session grants. */
@Service
@Transactional
@Slf4j
public class EnrollmentService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final EnrollmentRepository repository;
    private final ProjectService projects;
    private final Clock clock;
    private final EntityManager entities;

    EnrollmentService(EnrollmentRepository repository, ProjectService projects, Clock clock, EntityManager entities) {
        this.entities = entities;
        this.repository = repository;
        this.projects = projects;
        this.clock = clock;
    }

    record Pending(UUID id, String label, Instant expiresAt) {}
    record Session(UUID id, String label, UUID projectId, UUID researcherId, Instant createdAt, boolean revoked) {}

    /** A validated grant without credentials or other members' identities. */
    public record Access(UUID id, UUID projectId, UUID researcherId, String projectName) {}

    Pending request(String label, String proof) {
        final Instant now = clock.instant();
        repository.deleteByCreatedAtIsNullAndExpiresAtBefore(now);
        return repository.save(new Enrollment(label.strip(), digest(proof), now)).pending();
    }

    @PreAuthorize("hasRole('ADMIN')")
    List<Pending> pending() {
        return repository.findAllByApprovedAtIsNullAndExpiresAtAfterOrderByExpiresAtDesc(clock.instant())
                .stream().map(Enrollment::pending).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    List<Session> sessions() {
        return repository.findAllByCreatedAtIsNotNullOrderByCreatedAtDesc().stream().map(Enrollment::session).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    void approve(UUID id, UUID project, UUID researcher) {
        final Enrollment enrollment = locked(id);
        requireMembership(project, researcher);
        enrollment.approve(project, researcher, clock.instant());
        recordDecision(enrollment, "APR");
        LOG.info("Operator approved enrollment {} for researcher {} in project {}", id, researcher, project);
    }

    String redeem(UUID id, String proof) {
        final Enrollment enrollment = locked(id);
        final String token = secret();
        enrollment.redeem(digest(proof), digest(token), clock.instant());
        requireMembership(enrollment.project(), enrollment.researcher());
        return token;
    }

    @PreAuthorize("hasRole('ADMIN')")
    void revoke(UUID id) {
        final Enrollment target = locked(id);
        if (!target.revoked()) {
            target.revoke(clock.instant());
            recordDecision(target, "REV");
            LOG.info("Operator revoked session {}", id);
        }
    }

    @EventListener
    void removeGrants(ProjectService.MemberRemoved event) {
        for (final Enrollment target : repository.findByProjectIdAndResearcherIdAndRevokedAtIsNull(
                event.projectId(), event.researcherId())) {
            target.revoke(clock.instant());
            recordDecision(target, "REM");
        }
    }

    private void recordDecision(Enrollment target, String code) {
        final String actor = Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication()).getName();
        entities.persist(new EnrollmentDecision(target, actor, code, clock.instant()));
    }

    /** Resolves the bearer credential and verifies current membership on every call. */
    @Transactional(readOnly = true)
    public Optional<Access> authenticate(String token) {
        return repository.findByCredential(digest(token))
                .flatMap(row -> projects.findMembership(row.project(), row.researcher())
                        .map(project -> new Access(row.id(), project.id(), row.researcher(), project.name())));
    }

    private void requireMembership(UUID project, UUID researcher) {
        if (projects.findMembership(project, researcher).isEmpty()) {
            throw new IllegalStateException("Membership required");
        }
    }

    private Enrollment locked(UUID id) {
        return repository.findForUpdateById(id).orElseThrow(IllegalStateException::new);
    }

    static String secret() {
        final byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String digest(String value) {
        try {
            final MessageDigest sha = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
