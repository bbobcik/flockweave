# ADR 0003 Session enrollment

[Home](../../README.md) · [Pair a client](../guide.md#connect-a-client) · [Coordination architecture](0002-coordination-architecture.md)

Two clients can both call themselves “Research desk”.
How can you tell which one is asking for access?
**Compare the full request ID with the one displayed on the client you intend to authorize.**

## Status

Accepted on 23 December 2026 as the basis for individual session authorization.

## Context

Several chats can share the same local MCP configuration.
A client label can be reused, and an HTTP session identifier alone cannot tell the service which researcher is behind a request.
The operator needs a way to connect a particular client to one researcher in one project.

## Decision

![The client keeps a private proof. The operator checks the request ID and approves one researcher and project. The client exchanges the proof for a token.](enrollment.drawio.svg)

1. **Request.** The client receives a request ID and a randomly generated, high-entropy proof.
   The operator can see the ID in the dashboard.
   The proof stays with the requesting client.
2. **Approve.** The operator compares the complete ID, selects the researcher and project, and approves the request within ten minutes.
   If the IDs differ, leave the request unapproved and check which client initiated it.
3. **Redeem.** The original client exchanges the proof once for a bearer token.
   Anyone with that token can act as the assigned researcher within its scope.
4. **Check access.** On each call, the service checks whether the session has been revoked and whether the researcher is still a project member.

## Consequences

Use a separate process and credential environment for each identity.
Keep proofs and tokens out of chats.
If two chats share a token, they share its permissions even if their labels differ.
Use separate operating system accounts when local processes cannot be trusted with each other’s credentials.

To end access, revoke the session in the dashboard.
If a proof is lost or a request expires before redemption, [request a new pairing](../guide.md#request-access) and compare the new ID.

## Verification

Two concurrent Codex CLI 0.179.0 app-server processes on Windows used separate Codex homes and token environments.
Each started an ephemeral thread and called `session_info` and `list_projects` over Streamable HTTP against the same packaged service.

Each client saw only its own project.
Revoking one credential blocked that client while its peer retained access.
The separation persisted after restarting the service with the same file database.

The test used direct protocol calls without model prompts.
It did not test chats sharing a desktop process.
A [separate Claude Code exercise](../2026-12-23-integrated-trial.md#compatibility-and-scope) covered a smaller set of operations.
