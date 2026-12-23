package cz.auderis.flockweave.communication;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface CommunicationRepository extends JpaRepository<CommunicationEntry, UUID> {
    Optional<CommunicationEntry> findByProjectIdAndSenderIdAndClientId(UUID projectId, UUID senderId, UUID clientId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CommunicationEntry> findByIdAndProjectId(UUID id, UUID projectId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<CommunicationEntry> findByProjectIdAndRecipientIdAndAcknowledgedAtIsNullOrderByUrgentDescCreatedAtAscIdAsc(
            UUID projectId, UUID recipientId, Limit limit);
    List<CommunicationEntry> findByProjectIdOrderByCreatedAtAsc(UUID projectId);
    boolean existsByProjectIdAndRecipientIdAndUrgentTrueAndAcknowledgedAtIsNull(UUID projectId, UUID recipientId);
}
