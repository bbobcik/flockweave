package cz.auderis.flockweave.review;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.knowledge.FindingService;
import cz.auderis.flockweave.organization.ProjectService;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Keeps the recipient's released view separate from the investigation's private record. */
@Service
@Transactional
public class ReviewService {
    /** A reviewer's own contribution. */
    public record Assessment(boolean objection, String reason, Instant submittedAt) {}
    /** Recipient view excludes source IDs, identities, private rationale and other assessments. */
    public record Brief(UUID id, String question, List<Assessment> assessments, @Nullable Boolean accepted) {}
    /** Operational verdict recorded by an authorized lead. */
    public record Verdict(UUID actorId, Instant decidedAt, boolean accepted, String rationale) {}
    /** Internal history of a release. */
    public record Release(UUID briefId, UUID reviewerId, UUID releasedBy, Instant releasedAt, String question,
            List<Assessment> assessments) {}
    /** Private review history and paths from the conclusion to challenged premises. */
    public record History(List<Release> releases, List<Verdict> decisions, List<List<UUID>> challenges) {}

    private final EnrollmentService enrollment;
    private final ProjectService projects;
    private final InvestigationService investigations;
    private final FindingService findings;
    private final JdbcTemplate db;
    private final Clock clock;

    ReviewService(EnrollmentService enrollment, ProjectService projects, InvestigationService investigations,
            FindingService findings, JdbcTemplate db, Clock clock) {
        this.enrollment = enrollment;
        this.projects = projects;
        this.investigations = investigations;
        this.findings = findings;
        this.db = db;
        this.clock = clock;
    }

    /** Releases exactly the supplied question to one project member. */
    public UUID release(Access access, UUID investigation, UUID revision, UUID reviewer, String question) {
        authorize(access, investigation, revision);
        if (projects.findMembership(access.projectId(), reviewer).isEmpty() || reviewer.equals(access.researcherId())) {
            throw new IllegalArgumentException("Invalid reviewer");
        }
        final UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO fw_brief (id, project_id, revision_id, reviewer_id, released_by, session_id, released_at, question)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, id, access.projectId(), revision, reviewer, access.researcherId(), access.id(), clock.instant(), valid(question));
        return id;
    }

    /** Retrieves the researcher's own briefs. Prior exposure is unknown. */
    public List<Brief> briefs(Access access) {
        enrollment.requireActive(access);
        return db.query("""
                SELECT b.id, b.question, (SELECT v.accepted FROM fw_verdict v WHERE v.revision_id = b.revision_id
                    ORDER BY v.decided_at DESC LIMIT 1) FROM fw_brief b
                WHERE b.project_id = ? AND b.reviewer_id = ? ORDER BY b.released_at
                """, (row, index) -> new Brief(row.getObject(1, UUID.class), row.getString(2),
                assessments(row.getObject(1, UUID.class)), row.getObject(3, Boolean.class)),
                access.projectId(), access.researcherId());
    }

    /** Appends a reasoned assessment to a recipient-specific brief. */
    public Brief assess(Access access, UUID brief, boolean objection, String reason) {
        projects.lockProject(access.projectId());
        requireBrief(access, brief);
        db.update("""
                INSERT INTO fw_assessment (id, brief_id, author_id, session_id, submitted_at, objection, reason)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), brief, access.researcherId(), access.id(), clock.instant(), objection, valid(reason));
        return requireBrief(access, brief);
    }

    /** Records a decision without replacing previous decisions or individual assessments. */
    public History decide(Access access, UUID investigation, UUID revision, boolean accepted, String rationale) {
        authorize(access, investigation, revision);
        db.update("""
                INSERT INTO fw_verdict (id, revision_id, actor_id, session_id, decided_at, accepted, rationale)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), revision, access.researcherId(), access.id(), clock.instant(), accepted, valid(rationale));
        return history(access, investigation, revision);
    }

    /** Shows objections separately from the current operational decision. */
    public History history(Access access, UUID investigation, UUID revision) {
        final FindingService.Revision source = findings.require(access, investigation, revision);
        final List<Release> releases = db.query("""
                SELECT id, reviewer_id, released_by, released_at, question FROM fw_brief
                WHERE revision_id = ? ORDER BY released_at
                """, (row, index) -> new Release(row.getObject(1, UUID.class), row.getObject(2, UUID.class),
                row.getObject(3, UUID.class), row.getTimestamp(4).toInstant(), row.getString(5),
                assessments(row.getObject(1, UUID.class))), revision);
        final List<Verdict> decisions = db.query("""
                SELECT actor_id, decided_at, accepted, rationale FROM fw_verdict WHERE revision_id = ? ORDER BY decided_at
                """, (row, index) -> new Verdict(row.getObject(1, UUID.class), row.getTimestamp(2).toInstant(),
                row.getBoolean(3), row.getString(4)), revision);
        final List<List<UUID>> challenges = new ArrayList<>();
        final List<UUID> path = new ArrayList<>();
        FindingService.Revision current = source;
        while (true) {
            path.add(current.id());
            if (!db.queryForList("""
                    SELECT a.id FROM fw_assessment a JOIN fw_brief b ON b.id = a.brief_id
                    WHERE b.revision_id = ? AND a.objection LIMIT 1
                    """, current.id()).isEmpty()) {
                challenges.add(List.copyOf(path));
            }
            final UUID premise = current.claim().premiseId();
            if (premise == null) {
                break;
            }
            current = findings.require(access, investigation, premise);
        }
        return new History(releases, decisions, challenges);
    }

    private List<Assessment> assessments(UUID brief) {
        return db.query("""
                SELECT objection, reason, submitted_at FROM fw_assessment WHERE brief_id = ? ORDER BY submitted_at
                """, (row, index) -> new Assessment(row.getBoolean(1), row.getString(2), row.getTimestamp(3).toInstant()), brief);
    }

    private Brief requireBrief(Access access, UUID id) {
        return briefs(access).stream().filter(brief -> id.equals(brief.id())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Brief unavailable"));
    }

    private void authorize(Access access, UUID investigation, UUID revision) {
        projects.lockProject(access.projectId());
        if (!investigations.require(access, investigation).leadId().equals(access.researcherId())) {
            throw new IllegalArgumentException("Lead required");
        }
        findings.require(access, investigation, revision);
    }

    private String valid(String value) {
        if (value.isBlank() || value.length() > 4000) {
            throw new IllegalArgumentException("Invalid review text");
        }
        return value;
    }
}
