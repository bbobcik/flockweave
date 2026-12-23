package cz.auderis.flockweave.investigation;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import cz.auderis.flockweave.organization.ProjectService;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Maintains the investigation lead position independently of its current occupant. */
@Service
@Transactional
public class LeadershipService {
    /** Explicitly shared handover context. An offer alone confers no authority. */
    public record Offer(UUID id, UUID investigationId, String title, String instructions, Instant offeredAt) {}
    /** Effective term of a lead. */
    public record Term(UUID researcherId, Instant start, @Nullable Instant end) {}
    /** Proposed change of direction and its disposition, if any. */
    public record Proposal(UUID id, UUID authorId, String priorObjective, String objective, String reason,
            @Nullable Boolean accepted, @Nullable String decisionReason, @Nullable UUID decidedBy) {}
    /** Current scope, lead history, accepted handovers and proposed mandate changes. */
    public record Mandate(InvestigationService.View investigation, List<Term> terms, List<Offer> handovers,
            List<Proposal> proposals) {}

    private final InvestigationService investigations;
    private final EnrollmentService enrollment;
    private final ProjectService projects;
    private final JdbcTemplate db;
    private final Clock clock;

    LeadershipService(InvestigationService investigations, EnrollmentService enrollment, ProjectService projects,
            JdbcTemplate db, Clock clock) {
        this.investigations = investigations;
        this.enrollment = enrollment;
        this.projects = projects;
        this.db = db;
        this.clock = clock;
    }

    /** Replaces any outstanding nomination for this lead position. */
    public UUID nominate(Access access, UUID investigation, UUID successor, String instructions) {
        requireLead(access, investigation);
        if (successor.equals(access.researcherId()) || projects.findMembership(access.projectId(), successor).isEmpty()) {
            throw new IllegalArgumentException("Invalid successor");
        }
        final UUID id = UUID.randomUUID();
        cancelOpen(investigation);
        db.update("""
                INSERT INTO fw_handover (id, investigation_id, predecessor_id, successor_id, instructions, offered_at, session_id)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, id, investigation, access.researcherId(), successor, valid(instructions), clock.instant(), access.id());
        return id;
    }

    /** Withdraws the outstanding invitation. */
    public int withdraw(Access access, UUID investigation) {
        requireLead(access, investigation);
        return cancelOpen(investigation);
    }

    private int cancelOpen(UUID investigation) {
        return db.update("""
                UPDATE fw_handover SET cancelled_at = ? WHERE investigation_id = ?
                AND accepted_at IS NULL AND cancelled_at IS NULL
                """, clock.instant(), investigation);
    }

    /** Returns offers addressed to this researcher, excluding other private material. */
    public List<Offer> offers(Access access) {
        enrollment.requireActive(access);
        return db.query("""
                SELECT h.id, i.id, i.title, h.instructions, h.offered_at FROM fw_handover h
                JOIN fw_investigation i ON h.investigation_id = i.id
                WHERE i.project_id = ? AND h.successor_id = ? AND h.predecessor_id = i.lead_id
                    AND h.cancelled_at IS NULL AND h.accepted_at IS NULL ORDER BY h.offered_at
                """, (row, index) -> new Offer(row.getObject(1, UUID.class), row.getObject(2, UUID.class),
                row.getString(3), row.getString(4), row.getTimestamp(5).toInstant()), access.projectId(), access.researcherId());
    }

    /** Changes lead authority and records acknowledgment in one transaction. */
    public Mandate accept(Access access, UUID offerId) {
        projects.lockProject(access.projectId());
        final UUID investigation = offers(access).stream().filter(item -> item.id().equals(offerId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Offer unavailable")).investigationId();
        final Instant now = clock.instant();
        db.update("UPDATE fw_handover SET accepted_at = ? WHERE id = ?", now, offerId);
        db.update("UPDATE fw_appointment SET ended_at = ? WHERE investigation_id = ? AND ended_at IS NULL", now, investigation);
        db.update("""
                INSERT INTO fw_appointment (id, investigation_id, researcher_id, session_id, started_at)
                VALUES (?, ?, ?, ?, ?)
                """, UUID.randomUUID(), investigation, access.researcherId(), access.id(), now);
        db.update("UPDATE fw_investigation SET lead_id = ? WHERE id = ?", access.researcherId(), investigation);
        return mandate(access, investigation);
    }

    /** Submits a change without altering the existing mandate. */
    public UUID propose(Access access, UUID investigation, String objective, String reason) {
        projects.lockProject(access.projectId());
        final InvestigationService.View view = investigations.require(access, investigation);
        final UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO fw_proposal (id, investigation_id, author_id, session_id, proposed_at, objective, reason, prior_objective)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, id, investigation, access.researcherId(), access.id(), clock.instant(), valid(objective),
                valid(reason), view.objective());
        return id;
    }

    /** Rejects stale approvals if the mandate has changed since submission. */
    public Mandate decide(Access access, UUID investigation, UUID proposal, boolean accepted, String reason) {
        requireLead(access, investigation);
        final Mandate current = mandate(access, investigation);
        final Proposal item = current.proposals().stream().filter(p -> p.id().equals(proposal) && p.accepted() == null)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Proposal unavailable"));
        if (accepted) {
            if (!current.investigation().objective().equals(item.priorObjective())) {
                throw new IllegalArgumentException("Mandate changed");
            }
            db.update("UPDATE fw_investigation SET objective = ? WHERE id = ?", item.objective(), investigation);
        }
        db.update("""
                UPDATE fw_proposal SET accepted = ?, decision_reason = ?, decided_by = ?, decided_at = ?, decided_session = ?
                WHERE id = ?
                """, accepted, valid(reason), access.researcherId(), clock.instant(), access.id(), proposal);
        return mandate(access, investigation);
    }

    /** Reconstructs investigation context without consulting personal inboxes or copying grants. */
    public Mandate mandate(Access access, UUID investigation) {
        final InvestigationService.View current = investigations.require(access, investigation);
        final List<Term> terms = db.query("""
                SELECT researcher_id, started_at, ended_at FROM fw_appointment
                WHERE investigation_id = ? ORDER BY started_at
                """, (row, index) -> new Term(row.getObject(1, UUID.class), row.getTimestamp(2).toInstant(),
                row.getObject(3, Instant.class)), investigation);
        final List<Offer> history = db.query("""
                SELECT id, instructions, offered_at FROM fw_handover
                WHERE investigation_id = ? AND accepted_at IS NOT NULL ORDER BY accepted_at
                """, (row, index) -> new Offer(row.getObject(1, UUID.class), investigation, current.title(),
                row.getString(2), row.getTimestamp(3).toInstant()), investigation);
        final List<Proposal> proposals = db.query("""
                SELECT id, author_id, prior_objective, objective, reason, accepted, decision_reason, decided_by
                FROM fw_proposal WHERE investigation_id = ? ORDER BY proposed_at
                """, (row, index) -> new Proposal(row.getObject(1, UUID.class), row.getObject(2, UUID.class),
                row.getString(3), row.getString(4), row.getString(5), row.getObject(6, Boolean.class),
                row.getString(7), row.getObject(8, UUID.class)), investigation);
        return new Mandate(current, terms, history, proposals);
    }

    private void requireLead(Access access, UUID investigation) {
        projects.lockProject(access.projectId());
        if (!investigations.require(access, investigation).leadId().equals(access.researcherId())) {
            throw new IllegalArgumentException("Lead required");
        }
    }

    private String valid(String value) {
        if (value.isBlank() || value.length() > 4000) {
            throw new IllegalArgumentException("Invalid mandate text");
        }
        return value;
    }
}
