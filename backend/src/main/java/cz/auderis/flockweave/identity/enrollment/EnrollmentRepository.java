package cz.auderis.flockweave.identity.enrollment;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Enrollment> findForUpdateById(UUID id);

    Optional<Enrollment> findByCredential(String digest);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Enrollment> findByProjectIdAndResearcherIdAndRevokedAtIsNull(UUID projectId, UUID researcherId);

    List<Enrollment> findAllByApprovedAtIsNullAndExpiresAtAfterOrderByExpiresAtDesc(Instant now);

    List<Enrollment> findAllByCreatedAtIsNotNullOrderByCreatedAtDesc();

    long deleteByCreatedAtIsNullAndExpiresAtBefore(Instant limit);
}
