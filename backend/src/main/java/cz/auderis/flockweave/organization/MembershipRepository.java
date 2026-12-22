package cz.auderis.flockweave.organization;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface MembershipRepository extends JpaRepository<Membership, UUID> {
    List<Membership> findByResearcherId(UUID researcherId);
    List<Membership> findByProjectId(UUID projectId);
    Optional<Membership> findByProjectIdAndResearcherId(UUID projectId, UUID researcherId);
    void deleteByProjectIdAndResearcherId(UUID projectId, UUID researcherId);
}
