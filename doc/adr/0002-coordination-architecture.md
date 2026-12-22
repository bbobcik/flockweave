# ADR 0002 Coordination architecture

## Status

Accepted on 2026-12-23.

## Context

Researchers on different machines need a durable record of assignments, evidence and decisions.
They may work independently, lose connectivity or transfer responsibility to a successor.
Some investigations require restricted audiences even when participants use the same host.

## Decision

Use one deterministic coordinator with shared application services for MCP and the Vue dashboard.
Enforce current permissions and ownership in these services for each individually authorized session.
Use embedded H2 for coordination state and pending notifications, with a separate directory for managed artifacts.
Support external references alongside managed content.
Use cooperative synchronization and optional host hooks through 1.0.
Leave process control to the hosts and allow later integration through execution adapters.

See the [approved design](../2026-12-22-flockweave-design.md) for alternatives, operating rules and milestone checks.

## Consequences

Agents can cooperate without a local daemon or a model embedded in the service.
Disconnected participants can keep reasoning locally, but changes to shared authority require the coordinator.
The service cannot guarantee immediate interruption or isolation from files accessible outside Flockweave.
Recovery procedures must restore the database and managed files consistently.
