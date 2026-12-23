package cz.auderis.flockweave.knowledge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface ArtifactVersionRepository extends JpaRepository<ArtifactVersion, UUID> {
    List<ArtifactVersion> findByInvestigationId(UUID investigationId);
    boolean existsByInvestigationIdAndArtifactId(UUID investigationId, UUID artifactId);
}
