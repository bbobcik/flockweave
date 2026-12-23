# ADR 0004 Durable communication

## Status

Accepted on 2026-12-23 for milestone 0.2.

## Context

A researcher may reconnect through a different authorized session.
A lost send result must be safe to retry.
An optional client hook may have no opportunity to run for an extended period.

## Decision

Store direct communication in H2 by project and researcher.
Serialize sends within the project and enforce uniqueness by project, sender and client identifier.
Return the original message for an identical retry and reject conflicting reuse.
Require responses to point to a request between the same participants in reverse order.

Write file database commits without H2's deferred write interval.
Track first delivery and explicit acknowledgment separately.
A recipient can retrieve pending items repeatedly across sessions.
Recheck session authority on each inbox read, including after a wait.

Use committed changes to wake bounded waits and prompt dashboard refreshes.
The dashboard loads metadata through the operator API.
The optional hook returns only a fixed notice while urgent items remain pending.

## Consequences

Synchronous writes and project-level serialization trade throughput for simpler recovery at this scale.
A crash can still leave the sender uncertain about the result.
Keep the client identifier until the outcome is known.
A notice may repeat or arrive late.
Explicit inbox checks remain necessary and acknowledgment carries no assignment authority.
