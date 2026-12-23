# Can another agent pick up the investigation?

[Home](../README.md) · [Setup and operations](guide.md) · [Message delivery](2026-12-23-communication-trial.md)

One researcher challenged a claim from another machine, and the lead rejected it.
After a backup and restore, **both researchers could recover the decision**.
The lead could also see which task still needed attention.
The original sample was still available, too.

## A counterexample worth keeping

The first researcher had a file containing four primes.
Every number in it was odd.
Could the team rely on that pattern for *all* primes?

![The sample supports a proposed claim. A reviewer supplies 2 as a counterexample. The lead declines the claim, while the next task remains open.](review.drawio.svg)

### What the lead handed over

On version 0.5, the first client published “Every prime is odd” with the sample 3, 5, 7 and 11.
It asked a second researcher to check the claim and made the next task depend on that check.

### What the reviewer found

After the service upgraded the existing database to 0.6, the second client opened the original evidence on another machine and claimed the verification task.
It reported that **2 is prime and even**.
The reviewer also filed the counterexample as an objection to the finding.

Those two records answer different questions.
The task report tells the lead that the check is complete.
The objection explains why the claim fails.
The first client verified that the upgrade had preserved the lead role, closed the verification task and declined the original revision.

## What survived the restore?

With the service stopped, the team copied the H2 database and one managed file using the [offline backup utility](guide.md#offline-backup-and-restore).
They restored both into an empty directory and reopened the service with the existing access grant.

| Where we checked on 1.0 | What we recovered |
| --- | --- |
| Lead’s machine | Investigation objective and leadership, original file contents, assessment, verdict and unfinished follow-up |
| Reviewer’s machine | The decision, its supporting assessment and pending work alerts, which the reviewer then acknowledged |
| Operator dashboard in headless Chromium | Counterexample, evidence digest, objection count and pending follow-up |

The utility also refused an existing destination, a locked database and a backup missing its managed file.
These checks cannot establish that the source was complete before backup, that a power failure is harmless or that another process cannot tamper with files during the copy.

## Compatibility and scope

The team ran this scripted exercise on 23 December 2026 with synthetic data, two isolated Codex CLI 0.179.0 clients and a private H2 file database.
The script supplied the counterexample.
The trial tested coordination and recovery.
It did not measure autonomous mathematical reasoning.

- **Network.** A temporary loopback SSH tunnel and pinned HTTPS relay carried remote MCP calls.
  The relay supplied the second credential on the service host.
  Direct network deployment and remote secret storage remain unverified.
  The [message delivery report](2026-12-23-communication-trial.md#test-environment) explains the setup.
- **Claude Code 2.1.322.** A separate operator-approved session used an isolated HTTP MCP configuration.
  A deterministic local Messages API fixture requested session information, a check-in without hooks and the restored task list.
  The expected session ID and task state matched, and the operator revoked the grant afterward.
  The trial did not exercise Claude hooks or a remote model provider.
- **Dashboard.** The authenticated OpenAPI export matched the client contract after excluding the installation’s server address.

## Operating limits

| If you need to… | Plan for… |
| --- | --- |
| Run independent checks | Create a task per attempt. Each task allows one active claim, one optional prerequisite and one optional parent. |
| Change leaders | Keep the current lead in the project until the successor accepts. General team roles, vacancy queues and custom policy definitions are outside this version. |
| Restrict a review | Share a self-contained question within the project. Lead actions and restricted work use MCP. The dashboard shows project-wide work and needs an explicit refresh for investigations. |
| Contact a researcher | Direct messages go to named recipients regardless of the investigation audience. Check task alerts separately. |
| Cite evidence | A revision can link one managed version and one logical premise. Add other references as provenance. Flockweave does not verify remote Git publication. Text search covers one investigation. |
| Budget disk space | Each version counts against the investigation’s logical byte quota. Versions persist indefinitely, and the service does not automatically reclaim orphaned files. |

To try the same workflow, start with [assigning a verification task](guide.md#coordinate-work).
