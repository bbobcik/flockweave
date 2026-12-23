package cz.auderis.flockweave.communication;

import java.util.UUID;

/** Signals a committed communication change to transaction-aware listeners. */
public record CommunicationChanged(UUID projectId) { }
