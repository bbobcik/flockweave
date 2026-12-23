package cz.auderis.flockweave.work;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.organization.ProjectService;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Serializes ownership transitions and records attributable task history. */
@Service
@Transactional
public class TaskService {
    /** One immutable transition or checkpoint alert. */
    public record Event(@Nullable UUID attemptId, @Nullable UUID actorId, @Nullable UUID sessionId,
            Instant occurredAt, String action, String detail, @Nullable UUID notifyId) {}

    /** Current assignment and complete event history. */
    public record View(UUID id, String title, String description, int priority, boolean costly,
            @Nullable UUID directedTo, @Nullable UUID parentId, @Nullable UUID prerequisiteId,
            String state, @Nullable UUID attemptId, @Nullable UUID holderId, @Nullable Instant checkpointAt,
            boolean reminded, boolean escalated, List<Event> history) {}

    private final InvestigationService investigations;
    private final ProjectService projects;
    private final JdbcTemplate db;
    private final Clock clock;
    private final RecoveryPolicy policy;

    TaskService(InvestigationService investigations, ProjectService projects, JdbcTemplate db,
            Clock clock, RecoveryPolicy policy) {
        this.investigations = investigations;
        this.projects = projects;
        this.db = db;
        this.clock = clock;
        this.policy = policy;
    }

    /** Creates a task with optional direction, nesting and prerequisite. */
    public View create(Access access, UUID investigation, String title, String description, int priority,
            boolean costly, @Nullable UUID directedTo, @Nullable UUID parentId, @Nullable UUID prerequisiteId) {
        requireLead(access, investigation);
        if (title.isBlank() || title.length() > 180 || priority < 0 || priority > 100
                || (directedTo != null && projects.findMembership(access.projectId(), directedTo).isEmpty())) {
            throw new IllegalArgumentException("Invalid task");
        }
        if (parentId != null) {
            find(investigation, parentId);
        }
        if (prerequisiteId != null) {
            find(investigation, prerequisiteId);
        }
        final UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO fw_task (id, investigation_id, title, description, priority, costly, directed_to,
                    parent_id, prerequisite_id, state) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'OPEN')
                """, id, investigation, title, valid(description), priority, costly, directedTo, parentId, prerequisiteId);
        recordEvent(id, null, access, "CREATED", description, directedTo);
        return find(investigation, id);
    }

    /** Returns the visible work queue, highest priority first. */
    public List<View> list(Access access, UUID investigation) {
        investigations.require(access, investigation);
        return db.query("SELECT id FROM fw_task WHERE investigation_id = ? ORDER BY priority DESC, id",
                (row, index) -> row.getObject(1, UUID.class), investigation).stream().map(id -> find(investigation, id)).toList();
    }

    /** Changes priority and direction, fencing any displaced attempt with its exact ID. */
    public View redirect(Access access, UUID investigation, UUID task, @Nullable UUID attempt,
            @Nullable UUID recipient, int priority, String reason) {
        requireLead(access, investigation);
        final View current = find(investigation, task);
        if (priority < 0 || priority > 100 || "RESOLVED".equals(current.state())
                || !java.util.Objects.equals(current.attemptId(), attempt)
                || (recipient != null && projects.findMembership(access.projectId(), recipient).isEmpty())) {
            throw new IllegalArgumentException("Invalid reassignment");
        }
        if (attempt != null && !java.util.Objects.equals(current.holderId(), recipient)) {
            reopen(task);
            recordEvent(task, attempt, access, "DISPLACED", "Previous work may still be running", current.holderId());
        }
        db.update("UPDATE fw_task SET directed_to = ?, priority = ? WHERE id = ?", recipient, priority, task);
        recordEvent(task, attempt, access, "REDIRECTED", valid(reason), recipient);
        return find(investigation, task);
    }

    /** Starts an exclusive attempt on eligible work. */
    public View claim(Access access, UUID investigation, UUID task, int checkpointMinutes) {
        lock(access, investigation);
        final View current = find(investigation, task);
        final UUID prerequisite = current.prerequisiteId();
        if (!"OPEN".equals(current.state())
                || (current.directedTo() != null && !access.researcherId().equals(current.directedTo()))
                || (prerequisite != null && !"RESOLVED".equals(find(investigation, prerequisite).state()))) {
            throw new IllegalStateException("Task unavailable");
        }
        final UUID attempt = UUID.randomUUID();
        db.update("""
                UPDATE fw_task SET state = 'ACTIVE', attempt_id = ?, holder_id = ?, checkpoint_at = ?,
                    reminded = FALSE, escalated = FALSE WHERE id = ?
                """, attempt, access.researcherId(), deadline(checkpointMinutes), task);
        recordEvent(task, attempt, access, "CLAIMED", "Attempt started", null);
        return find(investigation, task);
    }

    /** Reports progress or submits an outcome for the lead's decision. */
    public View report(Access access, UUID investigation, UUID task, UUID attempt, String detail,
            int checkpointMinutes, boolean finished) {
        final UUID lead = lock(access, investigation);
        final View current = find(investigation, task);
        requireAttempt(current, attempt);
        if (!access.researcherId().equals(current.holderId()) || !"ACTIVE".equals(current.state())) {
            throw new IllegalStateException("Inactive attempt");
        }
        db.update("""
                UPDATE fw_task SET state = ?, checkpoint_at = ?, reminded = FALSE, escalated = FALSE WHERE id = ?
                """, finished ? "REPORTED" : "ACTIVE", finished ? null : deadline(checkpointMinutes), task);
        recordEvent(task, attempt, access, finished ? "REPORTED" : "PROGRESS", valid(detail), finished ? lead : null);
        return find(investigation, task);
    }

    /** Ends an attempt without disposing of the task. */
    public View release(Access access, UUID investigation, UUID task, UUID attempt, String reason) {
        final UUID lead = lock(access, investigation);
        final View current = find(investigation, task);
        requireAttempt(current, attempt);
        if (!access.researcherId().equals(current.holderId()) && !access.researcherId().equals(lead)) {
            throw new IllegalArgumentException("Cannot release attempt");
        }
        reopen(task);
        recordEvent(task, attempt, access, "RELEASED", valid(reason), current.holderId());
        return find(investigation, task);
    }

    /** Records a lead's decision on a specific reported attempt. */
    public View resolve(Access access, UUID investigation, UUID task, UUID attempt, String outcome) {
        requireLead(access, investigation);
        final View current = find(investigation, task);
        requireAttempt(current, attempt);
        if (!"REPORTED".equals(current.state())) {
            throw new IllegalStateException("Report required");
        }
        db.update("UPDATE fw_task SET state = 'RESOLVED' WHERE id = ?", task);
        recordEvent(task, attempt, access, "RESOLVED", valid(outcome), current.holderId());
        return find(investigation, task);
    }

    /** Processes missed checkpoints against server time, rechecking state under the project lock. */
    @Scheduled(fixedDelayString = "${flockweave.recovery.scan:PT30S}")
    public void recover() {
        final Instant now = clock.instant();
        final List<UUID> due = db.query("""
                SELECT DISTINCT i.project_id FROM fw_task t JOIN fw_investigation i ON t.investigation_id = i.id
                WHERE t.state = 'ACTIVE' AND t.checkpoint_at <= ? AND (NOT t.escalated OR NOT t.costly)
                ORDER BY i.project_id
                """, (row, index) -> row.getObject(1, UUID.class), now);
        for (final UUID project : due) {
            projects.lockProject(project);
            db.query("""
                    SELECT t.id, t.attempt_id, t.holder_id, t.checkpoint_at, t.reminded, t.escalated, t.costly, i.lead_id
                    FROM fw_task t JOIN fw_investigation i ON t.investigation_id = i.id
                    WHERE i.project_id = ? AND t.state = 'ACTIVE' AND t.checkpoint_at <= ?
                    """, row -> {
                final UUID task = row.getObject(1, UUID.class);
                final UUID attempt = row.getObject(2, UUID.class);
                final UUID holder = row.getObject(3, UUID.class);
                final Instant dueAt = row.getTimestamp(4).toInstant();
                if (!row.getBoolean(5)) {
                    db.update("UPDATE fw_task SET reminded = TRUE WHERE id = ?", task);
                    recordEvent(task, attempt, null, "REMINDER", "Checkpoint missed", holder);
                }
                if (!row.getBoolean(6) && !now.isBefore(dueAt.plus(policy.escalation()))) {
                    db.update("UPDATE fw_task SET escalated = TRUE WHERE id = ?", task);
                    recordEvent(task, attempt, null, "ESCALATED", "Lead intervention requested", row.getObject(8, UUID.class));
                }
                if (!row.getBoolean(7) && !now.isBefore(dueAt.plus(policy.escalation()).plus(policy.grace()))) {
                    reopen(task);
                    recordEvent(task, attempt, null, "REOPENED", "Previous work may still be running", holder);
                }
            }, project, now);
        }
    }

    private void reopen(UUID task) {
        db.update("""
                UPDATE fw_task SET state = 'OPEN', directed_to = NULL, holder_id = NULL, attempt_id = NULL,
                    checkpoint_at = NULL, reminded = FALSE, escalated = FALSE WHERE id = ?
                """, task);
    }

    private void requireAttempt(View current, UUID attempt) {
        if (!attempt.equals(current.attemptId()) || "RESOLVED".equals(current.state())) {
            throw new IllegalStateException("Attempt unavailable");
        }
    }

    private UUID lock(Access access, UUID investigation) {
        projects.lockProject(access.projectId());
        return investigations.require(access, investigation).leadId();
    }

    private void requireLead(Access access, UUID investigation) {
        if (!lock(access, investigation).equals(access.researcherId())) {
            throw new IllegalArgumentException("Lead required");
        }
    }

    private Instant deadline(int minutes) {
        if (minutes < 1 || minutes > 10080) {
            throw new IllegalArgumentException("Invalid checkpoint interval");
        }
        return clock.instant().plusSeconds(minutes * 60L);
    }

    private String valid(String detail) {
        if (detail.isBlank() || detail.length() > 4000) {
            throw new IllegalArgumentException("Invalid task detail");
        }
        return detail;
    }

    private void recordEvent(UUID task, @Nullable UUID attempt, @Nullable Access actor, String action,
            String detail, @Nullable UUID recipient) {
        db.update("""
                INSERT INTO fw_work_event (task_id, attempt_id, actor_id, session_id, occurred_at, action, detail, notify_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, task, attempt, actor == null ? null : actor.researcherId(), actor == null ? null : actor.id(),
                clock.instant(), action, detail, recipient);
    }

    private View find(UUID investigation, UUID task) {
        final List<Event> events = db.query("""
                SELECT attempt_id, actor_id, session_id, occurred_at, action, detail, notify_id
                FROM fw_work_event WHERE task_id = ? ORDER BY seq
                """, (row, index) -> new Event(row.getObject(1, UUID.class), row.getObject(2, UUID.class),
                row.getObject(3, UUID.class), row.getTimestamp(4).toInstant(), row.getString(5),
                row.getString(6), row.getObject(7, UUID.class)), task);
        return db.query("""
                SELECT id, title, description, priority, costly, directed_to, parent_id, prerequisite_id,
                    state, attempt_id, holder_id, checkpoint_at, reminded, escalated
                FROM fw_task WHERE id = ? AND investigation_id = ?
                """, (row, index) -> new View(row.getObject(1, UUID.class), row.getString(2), row.getString(3),
                row.getInt(4), row.getBoolean(5), row.getObject(6, UUID.class), row.getObject(7, UUID.class),
                row.getObject(8, UUID.class), row.getString(9), row.getObject(10, UUID.class),
                row.getObject(11, UUID.class), row.getObject(12, Instant.class), row.getBoolean(13),
                row.getBoolean(14), events), task, investigation).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Task unavailable"));
    }
}
