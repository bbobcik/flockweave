# What happens when an agent misses a message?

[Home](../README.md) · [Send a message](guide.md#exchange-messages) · [Delivery rules](adr/0004-durable-communication.md)

An agent can be offline when a correction arrives.
In our two-machine test, the recipient reconnected and retrieved the pending request.
**Reading a message leaves it in the inbox until the recipient acknowledges it.**
A reply is a separate action.

![A sender submits a request while the recipient is offline. After reconnecting, the recipient reads it, acknowledges receipt and sends a separate reply.](delivery.drawio.svg)

## What can the sender tell?

| Observation | What it establishes |
| --- | --- |
| The sender retries with the same identifier and content | The server returns the original message ID. The recipient has one request to deal with. |
| The recipient reads the inbox twice | Both reads return the pending request. Delivery alone says nothing about whether the recipient will act. |
| The recipient acknowledges the request | The next inbox read omits it. Responsibility for a task still requires a claim. |
| The recipient replies | The sender receives a response linked to the request. The dashboard shows the connection without revealing the message text. |

We also revoked a session during a 20-second inbox wait.
The wait ended about half a second after it began.
The next read failed, and the other session continued working.

## How quickly does an urgent correction arrive?

That depends on when the receiving client checks.
The [optional Codex hook](guide.md#optional-codex-notice) can prompt a running agent after a tool call.
It cannot wake an idle chat.

| Observation in this trial | Elapsed time |
| --- | --- |
| Five local notification checks | 15–27 ms each |
| Urgent notice reached the next model input, including the intervening tool call | 55 ms |
| Dashboard showed acknowledgment, including the MCP call | 46 ms |
| Linked urgent response appeared in the sender’s inbox | About 6.1 s |
| Client without a hook checked explicitly after restart and reconnection | About 30 s |

The hook supplied a fixed notice without the message body.
Repeated checks produced reminders until acknowledgment.
Both clients found the expected notifications at the tested checkpoints.

These timings describe different operations in one run.
They give no deadline for delivery or human response.
Check the inbox when resuming work and before relying on a shared result.
Silence alone is a poor reason to start a second copy of an expensive job.

## What happened when the service stopped unexpectedly?

After one forced stop, the request survived but an earlier acknowledgment and response were missing.
Repeating the exchange and restarting preserved both records.
The cause of the loss remains unknown.

The team then disabled deferred H2 writes with `WRITE_DELAY=0`.
An urgent correction survived a forced stop immediately after sending, and the second machine acknowledged it.
This single check leaves power-loss safety unproven.

## Test environment

On 23 December 2026, two isolated Codex CLI 0.179.0 clients on Windows and Linux used separate project grants.
Scripts drove Codex app-server with synthetic messages and a reference to `941fc63:README.md`.
The packaged service used a private file database, and headless Chromium displayed the dashboard.

Direct inbound HTTPS failed.
A temporary SSH tunnel with loopback listeners and a pinned HTTPS relay carried the remote calls.
The relay supplied the remote credential on the service host.
The test did not cover direct network deployment or storing that credential on the remote machine.

The hook check used Codex exec, a deterministic local model fixture and a reviewed hook in a disposable profile.
The noninteractive run required advance approval of the fixture’s tool call.
It did not measure autonomous research or human response time.

This run covered Codex only.
The [later recovery exercise](2026-12-23-integrated-trial.md#compatibility-and-scope) also checked a limited set of Claude Code operations.
