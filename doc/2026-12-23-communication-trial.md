# Communication trial on 2026-12-23

Two isolated Codex CLI 0.179.0 clients used separate project grants on Windows and Linux.
The packaged backend used a private file database.
A headless Chromium session exercised the operator dashboard.
The trial used synthetic messages and a reference to `941fc63:README.md`.
The clients were scripted through Codex app-server.
The hook test ran Codex exec with a deterministic local model fixture and a reviewed hook in a disposable profile.
No autonomous research or human response time was measured.

## Observations

- A disconnected recipient retrieved the request after restart.
  Retrying the send with the same identifier returned the original ID.
  Two reads before acknowledgment returned the same item, and the next read after acknowledgment was empty.
- The recipient sent an urgent response linked to the request.
  The dashboard showed presence and separate delivery, acknowledgment and response states without message bodies.
  The response appeared in the sender's inbox about 6.1 seconds after sending.
  The dashboard reflected acknowledgment in 46 ms including the MCP call.
- Five local notification calls took 15 to 27 ms each.
  An urgent correction injected during a Codex turn produced the fixed notice in the next model input after 55 ms including the intervening tool call.
  The body stayed out of that input.
  Repeated checks produced reminders until acknowledgment, then no notice.
- With hooks disabled the other machine retrieved an urgent correction at its next explicit check, about 30 seconds after sending including a restart and reconnection.
  No notification was missed at the tested checkpoints.
- Revocation interrupted a 20-second inbox wait about half a second after it began.
  A subsequent read failed and the other session remained usable.

## Interventions and limits

Direct inbound HTTPS failed.
A temporary SSH tunnel with loopback listeners and a pinned HTTPS relay carried the remote calls.
The relay supplied the remote session credential on the service host.
The trial did not validate direct network deployment or remote credential storage.
The isolated noninteractive hook test required prior approval of the fixture tool call.

After one forced process stop, an earlier acknowledgment and response were absent on restart.
The request survived.
Repeating the exchange and restarting preserved both records.
The cause was not isolated.
After setting H2 `WRITE_DELAY=0`, an urgent correction survived a forced stop immediately after send and was acknowledged on the other machine.
This check does not establish power-loss safety.

Keep explicit checks at resume and before acting on shared results.
Do not infer an interruption deadline or automatically reopen work from silence.
Claude Code compatibility remains untested.
