# ADR 0003 Session enrollment

## Status

Accepted on 2026-12-23 under the individual session authorization decision.

## Context

Multiple chats can use the same local MCP configuration.
A client label or transport session identifier cannot establish the researcher's identity.

## Decision

Use an operator-approved, time-limited pairing request and a separate high-entropy proof held by the client.
Compare the complete request identifier before approval.
Exchange the proof once for a fresh bearer credential bound to one researcher and project.
Check revocation and membership on each call.
Use separate client processes with distinct credential environments where a shared configuration cannot distinguish chats.

## Consequences

Shared credentials confer identical authority.
Allocate one isolated client environment per active identity and keep secrets out of the conversation.
Separate operating system accounts are needed when processes cannot trust each other with access to local credentials.

## Verification

Two concurrent Codex CLI 0.179.0 app-server processes on Windows used separate Codex homes and bearer environments.
Each started an ephemeral thread and called both tools over Streamable HTTP against one packaged service.
Each saw only its own project.
Revoking one credential denied that client and preserved access for its peer.
Reconnecting against the same file database after a service restart preserved the distinction.
These checks exercised MCP calls directly through the client protocol without model prompts.
They do not establish isolation between chats sharing a desktop process, or interoperability with Claude Code.
