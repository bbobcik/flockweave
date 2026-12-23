package cz.auderis.flockweave.activity;

import cz.auderis.flockweave.communication.CommunicationChanged;
import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Delivers committed activity changes to dashboard subscribers. */
@Component
public class ActivityEvents {
    private final Set<SseEmitter> subscribers = ConcurrentHashMap.newKeySet();
    /** Opens a subscription. */
    public SseEmitter subscribe() {
        final var emitter = new SseEmitter(120_000L);
        subscribers.add(emitter);
        emitter.onCompletion(() -> subscribers.remove(emitter));
        emitter.onTimeout(() -> subscribers.remove(emitter));
        emitter.onError(error -> subscribers.remove(emitter));
        try {
            emitter.send(SseEmitter.event().comment("connected"));
        } catch (IOException | IllegalStateException failure) {
            subscribers.remove(emitter);
            emitter.completeWithError(failure);
        }
        return emitter;
    }
    @TransactionalEventListener
    void communicationChanged(CommunicationChanged event) {
        publish(event.projectId());
    }
    @TransactionalEventListener
    void presenceChanged(PresenceService.Changed event) {
        publish(event.projectId());
    }
    @TransactionalEventListener
    void sessionRevoked(EnrollmentService.Revoked event) {
        publish(event.projectId());
    }
    private void publish(UUID projectId) {
        for (final SseEmitter emitter : Set.copyOf(subscribers)) {
            try {
                emitter.send(SseEmitter.event().name("changed").data(projectId.toString()));
            } catch (IOException | IllegalStateException exception) {
                subscribers.remove(emitter);
                emitter.complete();
            }
        }
    }
}
