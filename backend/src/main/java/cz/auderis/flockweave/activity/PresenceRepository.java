package cz.auderis.flockweave.activity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface PresenceRepository extends JpaRepository<Presence, UUID> {
    List<Presence> findByProjectId(UUID projectId);
}
