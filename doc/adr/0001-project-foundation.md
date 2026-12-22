# ADR 0001 Project foundation

## Status

Accepted on 2026-12-22.

## Context

Flockweave starts from an empty repository.
Flockweave helps research agents on different machines coordinate work and share findings.
The foundation fixes the shape, the stack and the working conventions before the first feature, so that later changes build on recorded decisions.

## Decision

- Call the application Flockweave to reflect how independent agents bring their findings together.
- Use Java 25 and Spring Boot with the Auderis Gradle conventions to keep backend builds consistent with other projects.
  Pin Gradle 9.9.4 with the wrapper and distribution checksum.
- Build Vue separately with npm and package the output with Spring Boot so one service can host the UI and API.
- Use embedded H2 to avoid requiring a separate database service.
- Prepare GitHub Actions for a public GitHub repository.
  Keep machine configuration private.
- Follow Para’s included Gradle build and ADR layout and both projects’ centralized dependency catalogs.
  Consume Para and Pennant from Maven Central.
  Omit library publication and signing because the deliverable is an application.

## Consequences

The UI build precedes backend packaging. The bootstrap includes no runnable application.
The coordination protocol, data model, deployment and access controls remain open for discussion.
