package cz.auderis.flockweave.activity;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Records session presence, including its hook declaration. */
@Service
public class PresenceService {
    /** Presence has changed for a project. */
    public record Changed(UUID projectId) { }
    private final PresenceRepository repository;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    PresenceService(PresenceRepository repository, Clock clock, ApplicationEventPublisher events) {
        this.repository = repository;
        this.clock = clock;
        this.events = events;
    }
    /** Records a session check-in and its hook capability. */
    @Transactional
    public void checkIn(Access access, boolean hooks) {
        repository.save(new Presence(access.id(), access.projectId(), access.researcherId(), clock.instant(), hooks));
        events.publishEvent(new Changed(access.projectId()));
    }
    /** Records activity without changing the existing hook declaration. */
    @Transactional
    public void seen(Access access) {
        final boolean hooks = repository.findById(access.id()).map(p -> p.hooks).orElse(false);
        checkIn(access, hooks);
    }
}
