package cz.auderis.flockweave.communication;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.organization.ProjectService;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Stores and retrieves project-scoped messages. */
@Service
@Transactional
public class CommunicationService {
    private final CommunicationRepository repository;
    private final EnrollmentService enrollment;
    private final ProjectService projects;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    CommunicationService(CommunicationRepository repository, EnrollmentService enrollment, ProjectService projects,
            ApplicationEventPublisher events, Clock clock) {
        this.repository = repository;
        this.enrollment = enrollment;
        this.projects = projects;
        this.events = events;
        this.clock = clock;
    }
    /** Sends a message, reusing an identical request with the same client identifier. */
    public Message send(EnrollmentService.Access access, UUID clientId, UUID recipientId, Kind kind,
            boolean urgent, String body, @Nullable UUID replyTo) {
        enrollment.requireActive(access);
        if (clientId == null || recipientId == null || kind == null || body == null || body.isBlank()
                || body.length() > 10000 || projects.findMembership(access.projectId(), recipientId).isEmpty()) {
            throw new IllegalArgumentException("Invalid communication");
        }
        projects.lockProject(access.projectId());
        final Optional<CommunicationEntry> existing = repository.findByProjectIdAndSenderIdAndClientId(
                access.projectId(), access.researcherId(), clientId);
        if (existing.isPresent()) {
            final CommunicationEntry entry = existing.orElseThrow();
            if (!entry.recipientId.equals(recipientId) || !entry.kind.equals(kind.name()) || entry.urgent != urgent
                    || !entry.body.equals(body) || !Objects.equals(entry.replyTo, replyTo)) {
                throw new IllegalArgumentException("Invalid communication");
            }
            return entry.message();
        }
        if (kind == Kind.RESPONSE) {
            if (replyTo == null) {
                throw new IllegalArgumentException("Invalid communication");
            }
            final CommunicationEntry request = repository.findByIdAndProjectId(replyTo, access.projectId())
                    .orElseThrow(() -> new IllegalArgumentException("Invalid communication"));
            if (!request.kind.equals(Kind.REQUEST.name()) || !request.senderId.equals(recipientId)
                    || !request.recipientId.equals(access.researcherId())) {
                throw new IllegalArgumentException("Invalid communication");
            }
        } else if (replyTo != null) {
            throw new IllegalArgumentException("Invalid communication");
        }
        final CommunicationEntry entry = repository.save(new CommunicationEntry(access.projectId(), clientId,
                access.researcherId(), recipientId, kind, urgent, body, clock.instant(), replyTo));
        events.publishEvent(new CommunicationChanged(access.projectId()));
        return entry.message();
    }
    /** Delivers pending communications, prioritizing urgent messages. */
    public List<Message> inbox(EnrollmentService.Access access, int limit) {
        enrollment.requireActive(access);
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("Invalid limit");
        }
        final List<CommunicationEntry> rows = repository
                .findByProjectIdAndRecipientIdAndAcknowledgedAtIsNullOrderByUrgentDescCreatedAtAscIdAsc(
                        access.projectId(), access.researcherId(), Limit.of(limit));
        boolean changed = false;
        for (final CommunicationEntry row : rows) {
            if (row.deliveredAt == null) {
                row.deliveredAt = clock.instant();
                changed = true;
            }
        }
        if (changed) {
            events.publishEvent(new CommunicationChanged(access.projectId()));
        }
        return rows.stream().map(CommunicationEntry::message).toList();
    }
    /** Acknowledges a recipient's message; repeat calls are harmless. */
    public Message acknowledge(EnrollmentService.Access access, UUID messageId) {
        enrollment.requireActive(access);
        final CommunicationEntry entry = repository.findByIdAndProjectId(messageId, access.projectId())
                .filter(row -> row.recipientId.equals(access.researcherId()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid communication"));
        if (entry.acknowledgedAt == null) {
            entry.acknowledgedAt = clock.instant();
            events.publishEvent(new CommunicationChanged(access.projectId()));
        }
        return entry.message();
    }
    /** Checks whether the researcher has urgent pending messages without delivering them. */
    @Transactional(readOnly = true)
    public boolean hasUrgent(EnrollmentService.Access access) {
        enrollment.requireActive(access);
        return repository.existsByProjectIdAndRecipientIdAndUrgentTrueAndAcknowledgedAtIsNull(
                access.projectId(), access.researcherId());
    }
    /** Lists a project's communications for the operator. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<Message> activity(UUID projectId) {
        return repository.findByProjectIdOrderByCreatedAtAsc(projectId).stream().map(CommunicationEntry::message).toList();
    }
}
