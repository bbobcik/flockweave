package cz.auderis.flockweave.communication;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Waits outside database transactions. A committed change is only a hint to reread the durable inbox. */
@Component
public class InboxWait {
    private final ConcurrentHashMap<CountDownLatch, UUID> waiting = new ConcurrentHashMap<>();
    private final CommunicationService messages;

    InboxWait(CommunicationService messages) {
        this.messages = messages;
    }

    /** Returns pending messages, or an empty list when the bounded wait expires. */
    public List<Message> receive(Access access, int limit, int seconds) {
        if (seconds < 0 || seconds > 20) {
            throw new IllegalArgumentException("Invalid wait");
        }
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (true) {
            final var signal = new CountDownLatch(1);
            waiting.put(signal, access.projectId());
            try {
                final List<Message> pending = messages.inbox(access, limit);
                if (!pending.isEmpty() || deadline - System.nanoTime() <= 0) {
                    return pending;
                }
                if (!signal.await(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)) {
                    return messages.inbox(access, limit);
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return List.of();
            } finally {
                waiting.remove(signal);
            }
        }
    }

    @TransactionalEventListener
    void changed(CommunicationChanged event) {
        wake(event.projectId());
    }

    @TransactionalEventListener
    void revoked(EnrollmentService.Revoked event) {
        wake(event.projectId());
    }

    private void wake(UUID projectId) {
        waiting.forEach((signal, project) -> {
            if (projectId.equals(project)) {
                signal.countDown();
            }
        });
    }
}
