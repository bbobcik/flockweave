# ADR 0005 Container distribution and offline recovery

## Status

Accepted on 23 December 2026.

## Context

A local evaluation should require only Docker and Compose once an image is published.
The same application also runs as a standalone JAR with an operator password supplied by file.
Database and evidence files must survive image replacement and stay consistent across restores.

## Decision

Publish one Linux AMD64 Temurin 25 JRE image to Docker Hub and GHCR on release publication.
Each registry updates independently under the [release rules](../container-releases.md).
Compose defaults to the latest stable image, a loopback host port and a named volume.
Allow explicit image, host binding, version and bind mount overrides.

Enable initial password generation in the image.
An explicit password file takes priority and an existing account takes precedence over both.
A generated password appears once on the container console.
It grants only setup access until the operator changes it and signs in again.
Store the requirement with the account so that restarting cannot skip it.

Run offline ZIP commands before Spring opens the database.
Use a separate Compose maintenance service to mount the host backup directory only during maintenance.
Restore into fresh storage and verify all files before installing the data.

## Consequences

Operators must protect first-start logs and arrange writable bind directories for UID 1000.
The application can run without access to the backup archive.
Restores require free space and downtime, and may bring back older credentials.
Existing standalone installations retain their bootstrap behavior.
See [operator guidance](../docker.md) for recovery precautions.
