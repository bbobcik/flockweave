# ADR 0001 Project foundation

[Home](../../README.md) · [Build the application](../guide.md#build-and-verify) · [Coordination architecture](0002-coordination-architecture.md)

Why build the dashboard separately if the operator only starts one application?
The separate build lets contributors use the Vue toolchain while the operator runs a single Java process with an embedded database.

## Status

Accepted on 2026-12-22.

## Context

At the start of the project, we needed a way to run the coordination service and the operator dashboard on one machine.
We also wanted contributors familiar with other Auderis projects to recognize the build and test conventions.

## Decision

- Call the application Flockweave to reflect how independent agents bring their findings together.
- Use Java 25 and Spring Boot with the Auderis Gradle conventions to keep backend builds consistent with other projects.
  Pin Gradle 9.9.4 with the wrapper and distribution checksum.
- Build Vue separately with npm and package the output with Spring Boot so one service can host the UI and API.
- Use embedded H2 to avoid requiring a separate database service.
- Prepare GitHub Actions for a public GitHub repository.
  Keep machine configuration private.
- Follow Para’s layout for the included Gradle build and architecture records.
  Centralize dependency versions as Para and Pennant do.
  Consume Para and Pennant from Maven Central.
  Omit library publication and signing because the deliverable is an application.

## Consequences

Build the dashboard before packaging the backend.
The initial setup established the build conventions before the first runnable feature.
Later decisions cover [coordination](0002-coordination-architecture.md), [client access](0003-session-enrollment.md) and [message delivery](0004-durable-communication.md).
