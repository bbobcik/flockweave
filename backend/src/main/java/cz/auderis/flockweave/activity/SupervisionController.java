package cz.auderis.flockweave.activity;

import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Operator projection confined to project-wide investigations. */
@RestController
@PreAuthorize("hasRole('ADMIN')")
@Transactional(readOnly = true)
public class SupervisionController {
    /** A project-wide mandate. */
    public record Mandate(UUID id, String title, String objective, String lead, List<WorkItem> tasks,
            List<Summary> findings) {}
    /** Assignment with checkpoint history. */
    public record WorkItem(UUID id, String title, String state, int priority, String holder,
            @Nullable Instant checkpointAt, boolean escalated, List<String> history) {}
    /** One revision with its own decision and evidence. */
    public record Summary(UUID id, String statement, String scope, String category, int number, String provenance,
            String decision, int objections, String evidence) {}

    private final JdbcTemplate db;

    SupervisionController(JdbcTemplate db) {
        this.db = db;
    }

    /** Lists public mandates with their work and revision-specific decisions. */
    @GetMapping("/api/projects/{projectId}/supervision")
    public List<Mandate> supervision(@PathVariable UUID projectId) {
        return db.query("""
                SELECT i.id, i.title, i.objective, r.name FROM fw_investigation i
                JOIN fw_researcher r ON r.id = i.lead_id
                WHERE i.project_id = ? AND NOT i.limited ORDER BY i.created_at DESC
                """, (row, index) -> new Mandate(row.getObject(1, UUID.class), row.getString(2),
                row.getString(3), row.getString(4), tasks(row.getObject(1, UUID.class)),
                findings(row.getObject(1, UUID.class))), projectId);
    }

    private List<WorkItem> tasks(UUID investigation) {
        return db.query("""
                SELECT t.id, t.title, t.state, t.priority, COALESCE(r.name, ''), t.checkpoint_at, t.escalated
                FROM fw_task t LEFT JOIN fw_researcher r ON r.id = COALESCE(t.holder_id, t.directed_to)
                WHERE t.investigation_id = ? ORDER BY t.escalated DESC, t.priority DESC, t.checkpoint_at
                """, (row, index) -> new WorkItem(row.getObject(1, UUID.class), row.getString(2),
                row.getString(3), row.getInt(4), row.getString(5), row.getObject(6, Instant.class),
                row.getBoolean(7), events(row.getObject(1, UUID.class))), investigation);
    }

    private List<String> events(UUID task) {
        return db.query("""
                SELECT e.occurred_at, COALESCE(r.name, 'Flockweave'), e.action, e.detail FROM fw_work_event e
                LEFT JOIN fw_researcher r ON r.id = e.actor_id WHERE e.task_id = ? ORDER BY e.seq DESC
                """, (row, index) -> row.getTimestamp(1).toInstant() + " · " + row.getString(2)
                + " · " + row.getString(3) + " · " + row.getString(4), task);
    }

    private List<Summary> findings(UUID investigation) {
        return db.query("""
                SELECT f.id, f.statement, f.scope, f.category, f.revision_number, f.provenance,
                    COALESCE((SELECT CASE WHEN v.accepted THEN 'Accepted' ELSE 'Declined' END
                        FROM fw_verdict v WHERE v.revision_id = f.id ORDER BY v.decided_at DESC LIMIT 1), 'Pending'),
                    (SELECT COUNT(*) FROM fw_assessment a JOIN fw_brief b ON a.brief_id = b.id
                        WHERE b.revision_id = f.id AND a.objection),
                    COALESCE(e.name || ' · SHA-256 ' || e.digest, '')
                FROM fw_revision f LEFT JOIN fw_artifact_version e ON e.id = f.version_id
                WHERE f.investigation_id = ? ORDER BY f.created_at DESC
                """, (row, index) -> new Summary(row.getObject(1, UUID.class), row.getString(2), row.getString(3),
                row.getString(4), row.getInt(5), row.getString(6), row.getString(7), row.getInt(8), row.getString(9)),
                investigation);
    }
}
