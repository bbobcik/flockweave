package cz.auderis.flockweave.knowledge;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService;
import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.organization.ProjectService;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/** Stores immutable artifact versions, scoped to an accessible investigation. */
@Slf4j
@Service
@Transactional
public class KnowledgeService {
    /** Metadata for one immutable artifact version. */
    public record Version(UUID id, UUID artifactId, UUID investigationId, String name, String digest, long size,
            UUID authorId, UUID sessionId, Instant createdAt) { }
    private final Clock clock;
    private final ArtifactVersionRepository versions;
    private final InvestigationService investigations;
    private final ProjectService projects;
    private final Path root;
    private final long quota;

    KnowledgeService(ArtifactVersionRepository versions, InvestigationService investigations, ProjectService projects, Clock clock,
            @Value("${flockweave.artifacts.root:./data/artifacts}") String root,
            @Value("${flockweave.artifacts.quota-bytes:104857600}") long quota) {
        this.versions = versions;
        this.clock = clock;
        this.investigations = investigations;
        this.projects = projects;
        this.root = Path.of(root);
        this.quota = quota;
    }

    /** Saves a version of an artifact in an investigation. */
    public Version store(EnrollmentService.Access access, UUID investigationId, String name, String base64,
            @Nullable UUID artifactId) {
        projects.lockProject(access.projectId());
        investigations.require(access, investigationId);
        if (name == null || name.isBlank() || name.length() > 255 || base64 == null || base64.length() > 14000000) {
            throw new IllegalArgumentException("Invalid artifact content or name");
        }
        final byte[] bytes = Base64.getDecoder().decode(base64);
        final List<ArtifactVersion> existing = versions.findByInvestigationId(investigationId);
        final long used = existing.stream().mapToLong(ArtifactVersion::size).sum();
        if (bytes.length > quota || used > quota - bytes.length) {
            throw new IllegalArgumentException("Artifact quota exceeded");
        }
        if (artifactId != null && !versions.existsByInvestigationIdAndArtifactId(investigationId, artifactId)) {
            throw new IllegalArgumentException("Artifact unavailable");
        }
        final String digest = digest(bytes);
        final Path path = root.resolve(digest);
        try {
            Files.createDirectories(root);
            if (!Files.exists(path)) {
                final Path temporary = Files.createTempFile(root, "upload-", ".tmp");
                try {
                    Files.write(temporary, bytes);
                    Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE);
                } finally {
                    Files.deleteIfExists(temporary);
                }
            }
            if (!digest(Files.readAllBytes(path)).equals(digest)) {
                LOG.error("Artifact verification failed: digest mismatch");
                throw new IllegalStateException("Artifact integrity check failed");
            }
        } catch (IOException e) {
            LOG.error("Artifact I/O failed: {}", e.getClass().getSimpleName());
            throw new IllegalStateException("Artifact storage failed", e);
        }
        final UUID stableId = artifactId == null ? UUID.randomUUID() : artifactId;
        final ArtifactVersion version = versions.save(new ArtifactVersion(UUID.randomUUID(), investigationId,
                stableId, name.strip(), digest, bytes.length, access.researcherId(), access.id(), clock.instant()));
        return view(version);
    }

    /** Reads verified content as base64. */
    @Transactional(readOnly = true)
    public String read(EnrollmentService.Access access, UUID investigationId, UUID versionId) {
        investigations.require(access, investigationId);
        final ArtifactVersion version = versions.findById(versionId)
                .filter(row -> row.investigationId().equals(investigationId))
                .orElseThrow(() -> new IllegalArgumentException("Artifact unavailable"));
        try {
            final byte[] bytes = Files.readAllBytes(root.resolve(version.digest()));
            if (!digest(bytes).equals(version.digest())) {
                LOG.error("Artifact verification failed: digest mismatch");
                throw new IllegalStateException("Artifact integrity check failed");
            }
            return Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            LOG.error("Artifact I/O failed: {}", e.getClass().getSimpleName());
            throw new IllegalStateException("Artifact read failed", e);
        }
    }

    /** Lists versions visible in an investigation. */
    @Transactional(readOnly = true)
    public List<Version> list(EnrollmentService.Access access, UUID investigationId) {
        investigations.require(access, investigationId);
        return versions.findByInvestigationId(investigationId).stream().map(this::view).toList();
    }

    private Version view(ArtifactVersion row) {
        return new Version(row.id(), row.artifactId(), row.investigationId(), row.name(), row.digest(), row.size(),
                row.authorId(), row.sessionId(), row.createdAt());
    }

    private String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
