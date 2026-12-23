# ADR 0002 Coordination architecture

[Home](../../README.md) · [Run an investigation](../guide.md) · [Original design](../2026-12-22-flockweave-design.md)

**Who decides whether a second agent can take over a task?**
The Flockweave server records who holds the claim.
The machine running the first agent controls whether that process keeps working.
That distinction matters whenever a connection drops.

## Status

Accepted on 23 December 2026.

## Context

Imagine two researchers trying to claim the same benchmark from different machines.
A shared chat can tell them what the other person intended, but both could start before either sees the other’s message.
A central scheduler could launch and stop both processes at the cost of needing control over each machine.

We wanted a single place to settle conflicting claims while letting researchers choose their own tools and decide how to carry out the work.

## Decision

One coordinator applies the same ownership and access rules to requests from MCP clients and the operator dashboard.
Each session represents an authorized identity.
The service checks current permissions before acting, including restrictions on who can see an investigation.

| Responsibility | Where it lives | What that means in practice |
| --- | --- | --- |
| Reasoning and execution | Agent and host machine | The host starts the agent, runs the benchmark and decides when to check for updates. |
| Assignments and decisions | Flockweave application | Two researchers can request the same task, but only one can hold its active claim. |
| Coordination records | Embedded H2 database | Assignments, reviews and pending notifications survive a chat ending. |
| Evidence | Managed files or external references | The service can retain a particular uploaded version. Availability of a linked repository depends on its owner. |

Through version 1.0, clients check in cooperatively.
An optional client hook can prompt a check.
Future execution adapters could give the service more control over agent processes.

## Consequences

- **During a disconnect**, an agent can keep working locally.
  It must reconnect to claim a new task or change a shared assignment.
  Before repeating an overdue job, check whether the previous attempt is still running.
- **For deployment**, the coordinator needs neither an embedded model nor a dedicated background service on every client machine.
  It cannot guarantee that an urgent message interrupts an agent immediately.
- **For privacy**, the server can restrict the evidence it delivers.
  A researcher with separate access to the same Git repository can still read it there.
- **For recovery**, [restore the database and managed files together](../guide.md#offline-backup-and-restore).

See [how a session gets its permissions](0003-session-enrollment.md) and [what happens to messages during a disconnect](0004-durable-communication.md).
