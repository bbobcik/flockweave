package cz.auderis.flockweave.activity;

import cz.auderis.flockweave.communication.CommunicationService;
import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.organization.ProjectService;
import cz.auderis.flockweave.organization.ProjectSummary;
import io.swagger.v3.oas.annotations.Hidden;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Read-only operator view of project communication and presence. */
@RestController
@PreAuthorize("hasRole('ADMIN')")
public class ActivityController {
    /** A project participant and their latest presence. */
    public record Participant(UUID researcherId, String name, @Nullable Instant lastSeenAt, boolean online) { }
    /** Message metadata, deliberately excluding its body. */
    public record ActivityItem(UUID id, UUID senderId, UUID recipientId, String kind, boolean urgent,
            Instant createdAt, @Nullable Instant deliveredAt, @Nullable Instant acknowledgedAt, @Nullable UUID replyTo) { }
    /** The operator activity view. */
    public record Activity(List<Participant> participants, List<ActivityItem> messages) { }
    private final ProjectService projects;
    private final CommunicationService communication;
    private final EnrollmentService enrollment;
    private final PresenceRepository presence;
    private final Clock clock;
    private final ActivityEvents events;
    ActivityController(ProjectService projects, CommunicationService communication, EnrollmentService enrollment,
            PresenceRepository presence, Clock clock, ActivityEvents events) {
        this.projects = projects;
        this.communication = communication;
        this.enrollment = enrollment;
        this.presence = presence;
        this.clock = clock;
        this.events = events;
    }
    /** Returns project activity without message bodies. */
    @GetMapping("/api/projects/{projectId}/activity")
    public Activity projectActivity(@PathVariable UUID projectId) {
        final ProjectSummary project = projects.listProjects().stream().filter(p -> p.id().equals(projectId))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        final List<Presence> sessions = presence.findByProjectId(projectId);
        final List<Participant> participants = projects.listResearchers().stream()
                .filter(r -> project.researcherIds().contains(r.id()))
                .map(r -> {
                    final List<Presence> matching = sessions.stream().filter(p -> p.researcherId.equals(r.id())).toList();
                    final @Nullable Instant latest = matching.stream().map(p -> p.lastSeenAt).max(Instant::compareTo).orElse(null);
                    final boolean online = matching.stream().anyMatch(p -> p.lastSeenAt.isAfter(clock.instant().minus(Duration.ofMinutes(2)))
                            && enrollment.isActive(p.sessionId));
                    return new Participant(r.id(), r.name(), latest, online);
                }).toList();
        final List<ActivityItem> messages = communication.activity(projectId).stream()
                .map(m -> new ActivityItem(m.id(), m.senderId(), m.recipientId(), m.kind().name(), m.urgent(),
                        m.createdAt(), m.deliveredAt(), m.acknowledgedAt(), m.replyTo())).toList();
        return new Activity(participants, messages);
    }
    /** Subscribes to committed project changes. */
    @Hidden
    @GetMapping(value = "/api/activity/events", produces = "text/event-stream")
    public SseEmitter events() { return events.subscribe(); }
}
