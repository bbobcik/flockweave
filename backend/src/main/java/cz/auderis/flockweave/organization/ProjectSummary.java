package cz.auderis.flockweave.organization;

import java.util.List;
import java.util.UUID;

/** Project details visible to an authorized caller. */
public record ProjectSummary(UUID id, String name, List<UUID> researcherIds) {
    /** Keeps membership immutable. */
    public ProjectSummary { researcherIds = List.copyOf(researcherIds); }
}
