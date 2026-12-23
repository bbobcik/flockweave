package cz.auderis.flockweave.knowledge;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.organization.ProjectService;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Appends attributable revisions and pins evidence and logical premises to immutable versions. */
@Service
@Transactional
public class FindingService {
    /** A published statement with explicit limits and sources. */
    public record Claim(String category, String statement, String scope, String provenance,
            @Nullable UUID versionId, @Nullable UUID premiseId) {}

    /** A finding revision. Only the latest revision may be extended. */
    public record Revision(UUID id, UUID findingId, int number, UUID authorId, UUID sessionId,
            Instant createdAt, Claim claim) {}

    private final InvestigationService investigations;
    private final ProjectService projects;
    private final ArtifactVersionRepository versions;
    private final JdbcTemplate db;
    private final Clock clock;

    FindingService(InvestigationService investigations, ProjectService projects, ArtifactVersionRepository versions,
            JdbcTemplate db, Clock clock) {
        this.investigations = investigations;
        this.projects = projects;
        this.versions = versions;
        this.db = db;
        this.clock = clock;
    }

    /** Publishes a new finding or revises the specified current version. */
    public Revision publish(Access access, UUID investigation, @Nullable UUID previous, Claim claim) {
        projects.lockProject(access.projectId());
        final UUID lead = investigations.require(access, investigation).leadId();
        if (claim.category().isBlank() || claim.category().length() > 100
                || List.of(claim.statement(), claim.scope(), claim.provenance()).stream()
                .anyMatch(value -> value.isBlank() || value.length() > 4000)) {
            throw new IllegalArgumentException("Invalid finding");
        }
        final UUID version = claim.versionId();
        if (version != null && versions.findById(version)
                .filter(row -> row.investigationId().equals(investigation)).isEmpty()) {
            throw new IllegalArgumentException("Evidence unavailable");
        }
        if (claim.premiseId() != null) {
            require(access, investigation, claim.premiseId());
        }
        UUID finding = UUID.randomUUID();
        int number = 1;
        if (previous != null) {
            final Revision base = require(access, investigation, previous);
            if ((!lead.equals(access.researcherId()) && !base.authorId().equals(access.researcherId()))
                    || !db.queryForList("SELECT id FROM fw_revision WHERE finding_id = ? AND revision_number > ?",
                    base.findingId(), base.number()).isEmpty()) {
                throw new IllegalArgumentException("Cannot revise this version");
            }
            finding = base.findingId();
            number = base.number() + 1;
        }
        final UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO fw_revision (id, investigation_id, finding_id, revision_number, author_id, session_id,
                    created_at, category, statement, scope, provenance, version_id, premise_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, id, investigation, finding, number, access.researcherId(), access.id(), clock.instant(),
                claim.category(), claim.statement(), claim.scope(), claim.provenance(), version, claim.premiseId());
        return require(access, investigation, id);
    }

    /** Resolves a particular revision within its current audience. */
    public Revision require(Access access, UUID investigation, UUID revision) {
        return search(access, investigation, "", "").stream().filter(item -> item.id().equals(revision))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Revision unavailable"));
    }

    /** Searches all visible revisions within an investigation, newest first. */
    public List<Revision> search(Access access, UUID investigation, String query, String category) {
        investigations.require(access, investigation);
        final String term = query.toLowerCase(Locale.ROOT);
        return db.query("""
                SELECT id, finding_id, revision_number, author_id, session_id, created_at, category, statement,
                    scope, provenance, version_id, premise_id FROM fw_revision
                WHERE investigation_id = ? ORDER BY created_at DESC, revision_number DESC
                """, (row, index) -> new Revision(row.getObject(1, UUID.class), row.getObject(2, UUID.class),
                row.getInt(3), row.getObject(4, UUID.class), row.getObject(5, UUID.class), row.getTimestamp(6).toInstant(),
                new Claim(row.getString(7), row.getString(8), row.getString(9), row.getString(10),
                        row.getObject(11, UUID.class), row.getObject(12, UUID.class))), investigation).stream()
                .filter(item -> category.isEmpty() || category.equalsIgnoreCase(item.claim().category()))
                .filter(item -> List.of(item.claim().statement(), item.claim().scope(), item.claim().provenance())
                        .stream().anyMatch(value -> value.toLowerCase(Locale.ROOT).contains(term))).toList();
    }
}
