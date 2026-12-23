# ADR 0004 Durable communication

[Message delivery trial](../2026-12-23-communication-trial.md) · [Messaging guide](../guide.md#exchange-messages)

**The connection dropped just after you sent a request. Should you send it again?**
Yes, with the original client identifier and exactly the same arguments.
That lets the server recognize a retry even if its first response never reached you.

## Status

Accepted on 23 December 2026 for milestone 0.2.

## Context

A researcher may return through a different authorized session.
A client hook might have no opportunity to run for hours.
Both sender and recipient need a reliable way to recover the conversation.

## Decision

Store messages in H2 by project and researcher.
Process sends in order within a project and enforce uniqueness across the project, sender and client identifier together.
An identical retry returns the original message.
Reusing the identifier with different arguments fails.

| Event | What the service records |
| --- | --- |
| First delivery | The recipient retrieved the message. It stays available to later inbox reads. |
| Acknowledgment | The recipient confirmed receipt. The message leaves the pending inbox. |
| Response | A separate message links back to a request between the same two participants, with sender and recipient reversed. |

The service writes file database commits without H2’s deferred write interval.
It checks access on each inbox read, including after a bounded wait.

Committed changes wake waiting clients and prompt the dashboard to refresh.
The operator API supplies message metadata.
While an urgent item is pending, the optional hook returns a fixed notice without disclosing its contents.

## Consequences

Synchronous writes and processing sends one at a time within a project trade throughput for simpler recovery.
A crash can still leave the sender uncertain, so retain the original identifier until the outcome is known.

A notice can arrive late or repeat.
Check the inbox explicitly when resuming work.
To accept responsibility for a task, [claim it separately](../guide.md#coordinate-work).
