# Flockweave integrated trial on 2026-12-23

## Scenario

The trial used synthetic data, two isolated Codex CLI 0.179.0 clients on separate machines and a private H2 file database.
No agent was asked to solve a research problem autonomously.

1. On 0.5 the first client proposed that every prime is odd.
   It attached the sample 3, 5, 7 and 11, requested verification from the other researcher and created a follow-up dependent on verification.
2. The 0.6 service upgraded the existing database.
   The second machine read the original evidence, claimed the verification and submitted the counterexample 2 as a task report and a review objection.
   The first client confirmed the backfilled lead appointment, resolved the verification and declined the original revision.
3. With the service stopped, the PowerShell utility backed up the H2 file and one managed file and restored them into an empty directory.
   Separate negative checks rejected an existing destination, a locked database and a backup missing its managed file.
4. The restored service reopened the original grant and data.
   On 1.0 the first client verified the mandate, evidence bytes, assessment, disposition and unresolved follow-up.
   The second machine independently recovered the decision, its assessment and the work alerts, then acknowledged the alerts.
5. Headless Chromium opened the packaged dashboard and displayed the counterexample, evidence digest, objection count and pending follow-up.
   The authenticated OpenAPI export matched the client contract after excluding the local server address.

## Compatibility and scope

The remote client used a temporary loopback SSH tunnel and pinned HTTPS relay as in the [communication trial](2026-12-23-communication-trial.md).
The relay supplied the second grant.
This tests cross-machine MCP and persistence, with direct network deployment and remote secret storage outside the trial.

Claude Code 2.1.322 used a separate operator-approved enrollment and isolated HTTP MCP configuration.
A local deterministic Messages API fixture requested session information, a check-in without hooks and the restored task list.
The fixture verified the expected session ID and task state.
The grant was revoked after the test.
Claude hooks and remote provider behavior were not tested.

## Operating limits

- Each investigation has one lead position.
  Its incumbent stays responsible until the nominee acknowledges the handover.
  Appoint a successor before removing a lead's project membership.
  General team roles, vacant position queues and custom policy definitions remain outside this implementation.
- Use separate tasks for independent attempts.
  Each task has one exclusive claim, one optional prerequisite and one optional parent.
  Task alerts are separate from the direct-message inbox.
  Refresh investigations explicitly on the dashboard.
- The operator can inspect project-wide work in the dashboard.
  Lead actions and restricted research use project-scoped MCP sessions.
  Direct messages have their own explicit recipients and do not inherit an investigation audience.
- Reviews release a self-contained question within one project.
  A finding revision can cite one managed version and one logical premise.
  Record additional references as provenance.
  External Git references are descriptive and the service does not verify a remote publication.
  Search matches text within one investigation.
- The artifact quota counts logical bytes per investigation.
  The service retains versions indefinitely and has no automatic reclamation of orphaned files.
  The offline copy utility targets the default data layout and a trusted local filesystem.
  Its checks do not prove power-loss safety, completeness of an already damaged source or resistance to concurrent malicious file replacement.
