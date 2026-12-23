package cz.auderis.flockweave.investigation;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import cz.auderis.flockweave.organization.ProjectService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/** Controls access to investigations and their contents. */
@Service
@Transactional
public class InvestigationService {
    /** Current mandate and responsible researcher. */
    public record View(UUID id, UUID projectId, UUID leadId, String title, String objective, boolean limited) {}

    private final EnrollmentService enrollment;
    private final ProjectService projects;
    private final JdbcTemplate db;
    private final Clock clock;

    InvestigationService(EnrollmentService enrollment, ProjectService projects, JdbcTemplate db, Clock clock) {
        this.enrollment = enrollment;
        this.projects = projects;
        this.db = db;
        this.clock = clock;
    }

    /** Opens a new investigation with the initiating researcher as lead. */
    public View create(Access access, String title, String objective) {
        return create(access, title, objective, false);
    }

    /** Creates the investigation with the chosen audience in the same transaction. */
    public View create(Access access, String title, String objective, boolean limited) {
        projects.lockProject(access.projectId());
        enrollment.requireActive(access);
        if (title.isBlank() || title.length() > 180 || objective.isBlank() || objective.length() > 4000) {
            throw new IllegalArgumentException("Invalid mandate");
        }
        final UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO fw_investigation (id, project_id, lead_id, title, objective, created_at, session_id, limited)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, id, access.projectId(), access.researcherId(), title, objective, clock.instant(), access.id(), limited);
        db.update("""
                INSERT INTO fw_appointment (id, investigation_id, researcher_id, session_id, started_at)
                VALUES (?, ?, ?, ?, ?)
                """, UUID.randomUUID(), id, access.researcherId(), access.id(), clock.instant());
        return require(access, id);
    }

    /** Grants or removes a personal invitation to a restricted investigation. */
    public View invite(Access access, UUID investigation, UUID researcher, boolean grant) {
        projects.lockProject(access.projectId());
        final View current = require(access, investigation);
        if (!current.leadId().equals(access.researcherId()) || !current.limited()
                || current.leadId().equals(researcher) || projects.findMembership(access.projectId(), researcher).isEmpty()) {
            throw new IllegalArgumentException("Invalid audience change");
        }
        if (grant) {
            db.update("MERGE INTO fw_audience (investigation_id, researcher_id) VALUES (?, ?)", investigation, researcher);
        } else {
            db.update("DELETE FROM fw_audience WHERE investigation_id = ? AND researcher_id = ?", investigation, researcher);
        }
        return current;
    }

    /** Lists only mandates visible to the current session. */
    public List<View> list(Access access) {
        enrollment.requireActive(access);
        return db.query("""
                SELECT id, project_id, lead_id, title, objective, limited
                FROM fw_investigation i WHERE project_id = ? AND (NOT limited OR lead_id = ?
                    OR EXISTS (SELECT 1 FROM fw_audience a WHERE a.investigation_id = i.id AND a.researcher_id = ?))
                ORDER BY created_at, id
                """, (row, index) -> new View(row.getObject(1, UUID.class), row.getObject(2, UUID.class),
                row.getObject(3, UUID.class), row.getString(4), row.getString(5), row.getBoolean(6)),
                access.projectId(), access.researcherId(), access.researcherId());
    }

    /** Resolves a visible investigation or rejects the request without revealing its existence. */
    public View require(Access access, UUID investigationId) {
        return list(access).stream().filter(item -> item.id().equals(investigationId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Investigation unavailable"));
    }
}
