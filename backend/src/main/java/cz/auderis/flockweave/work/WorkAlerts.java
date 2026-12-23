package cz.auderis.flockweave.work;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import cz.auderis.flockweave.investigation.InvestigationService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Recipient-specific catch-up from the durable task history. */
@Service
@Transactional
public class WorkAlerts {
    /** A pointer to a task, without private work details. */
    public record Alert(UUID id, UUID investigationId, UUID taskId, String action, Instant occurredAt) {}

    private final InvestigationService investigations;
    private final JdbcTemplate db;
    private final Clock clock;

    WorkAlerts(InvestigationService investigations, JdbcTemplate db, Clock clock) {
        this.investigations = investigations;
        this.db = db;
        this.clock = clock;
    }

    /** Rechecks audience membership before exposing even the existence of pending alerts. */
    public List<Alert> pending(Access access) {
        final Set<UUID> visible = investigations.list(access).stream()
                .map(InvestigationService.View::id).collect(Collectors.toSet());
        return db.query("""
                SELECT e.alert_id, t.investigation_id, t.id, e.action, e.occurred_at
                FROM fw_work_event e JOIN fw_task t ON e.task_id = t.id
                JOIN fw_investigation i ON t.investigation_id = i.id
                WHERE i.project_id = ? AND e.notify_id = ? AND e.acknowledged_at IS NULL
                ORDER BY e.seq DESC
                """, (row, index) -> new Alert(row.getObject(1, UUID.class), row.getObject(2, UUID.class),
                row.getObject(3, UUID.class), row.getString(4), row.getTimestamp(5).toInstant()),
                access.projectId(), access.researcherId()).stream()
                .filter(item -> visible.contains(item.investigationId())).toList();
    }

    /** Acknowledgment neither claims the task nor changes its next checkpoint. */
    public boolean acknowledge(Access access, UUID alert) {
        if (pending(access).stream().noneMatch(item -> alert.equals(item.id()))) {
            throw new IllegalArgumentException("Alert unavailable");
        }
        return db.update("""
                UPDATE fw_work_event SET acknowledged_at = ? WHERE alert_id = ? AND notify_id = ?
                AND acknowledged_at IS NULL
                """, clock.instant(), alert, access.researcherId()) == 1;
    }

    /** Only checkpoint failures trigger a tool hook. */
    public boolean urgent(Access access) {
        return pending(access).stream().anyMatch(item -> switch (item.action()) {
            case "REMINDER", "ESCALATED", "REOPENED", "DISPLACED" -> true;
            default -> false;
        });
    }
}
