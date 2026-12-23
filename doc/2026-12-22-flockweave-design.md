# Flockweave scope and high-level architecture

This document records the original design and the checks proposed for each release.
For instructions, start with the [operator guide](guide.md).
For results, see [message delivery across machines](2026-12-23-communication-trial.md) and [review and recovery](2026-12-23-integrated-trial.md).

## What should survive a handover?

Flockweave lets researchers working in separate chats on different machines coordinate an investigation without asking a human to relay each update.
The project owner can see what changed, what evidence supports a result and where a decision is needed.
If a researcher loses a chat or client machine, a successor should be able to recover the work from the coordinator.

Approved on 2026-12-23, including the operating defaults, trial clients and milestone acceptance criteria.
The [project foundation](adr/0001-project-foundation.md) records the accepted technology choices.
The [coordination architecture](adr/0002-coordination-architecture.md) records the service boundary.

## Confirmed decisions

### 1. Active coordination with room for execution adapters

Flockweave manages the shared state of work across independent agents and machines.
It can enforce rules for assignments, ownership, priorities and deadlines.
Participants retain responsibility for reasoning and execution.

A collaboration platform alone would leave coordination rules to the participants.
Full orchestration would require control of agent processes and their host environments.
The selected approach lets participants cooperate through a common service while leaving room for future adapters that can start, wake or suspend agents.

### 2. Controlled disclosure

Published information is visible to project members by default.
An investigation can restrict its audience and release selected findings later.
This preserves routine collaboration while allowing separate attempts and blind review.

Flockweave controls information delivered through its own interfaces.
It cannot erase prior knowledge or prevent access through an independently accessible Git repository.

### 3. Persistent positions, researchers and sessions

A position preserves a mandate across changes of personnel.
A researcher is an individual participant with a history that can span multiple sessions.
A session identifies a particular execution context.
Changing chats can start a new session for the same researcher.
Appointing a successor changes the researcher occupying the position.

Session identity alone fragments attribution across restarts.
A persistent researcher alone cannot express succession while preserving the original mandate.
Keeping all three identities lets a project distinguish continuity of work from continuity of authorship.

### 4. Bounded autonomy

Researchers choose their methods and can initiate subordinate work within their mandate.
They may explore unexpected leads within agreed limits and propose new investigations.
Material changes of direction require approval from someone authorized to change the mandate.
Projects can vary these limits by investigation and position.

This leaves room for discovery without requiring approval for every step or letting a researcher unilaterally redirect a team.

### 5. Graduated recovery

Track presence, meaningful progress and authority over work separately.
An expected checkpoint can account for a long computation.
A missed checkpoint triggers escalating warnings and a recovery period before the work becomes eligible for reassignment.
Policy can authorize automatic reassignment after that period.

This avoids both indefinite blocking and immediate loss of ownership on a missed check-in.
Returning researchers can contribute late findings with attribution, subject to current access rules.
They cannot use expired authority to change the successor's work.

### 6. Plural assessments and operational acceptance

Keep the nature of a claim, its evidence and individual assessments separate from a project's decision to rely on it.
Each reviewer can record a reasoned assessment of a specific revision.
Preserve disagreement even after the project reaches a decision.
A project can leave acceptance undecided.

An authoritative verdict alone would obscure disagreement.
Counting agreement alone would overlook shared mistakes.
An acceptance decision tells participants how to proceed while leaving the underlying reasoning open to review.

### 7. Cooperative synchronization

The first release supports two levels of integration through one coordination protocol.

1. All participants using MCP can check in, wait for a bounded period and catch up after reconnecting.
2. Supported hosts can also use optional hooks to report presence, signal urgent updates and help restore context after compaction.

Negotiate capabilities for each session so the coordinator can set realistic expectations for responsiveness, checkpoints and recovery.
Keep a persistent local companion service for a later release.
Agents can cooperate without installing a background service on every machine.

### 8. Individually authorized sessions

Each agent session needs authorization to represent a specific researcher.
A shared installation may identify the connecting client, but it cannot grant every chat the right to assume any researcher identity.
Flockweave checks current permissions for each operation, including access to the inbox through hooks.

This supports separate audiences without requiring a dedicated machine for every researcher.
Protecting data from other processes that can read the same local files or credentials still requires host isolation.

### 9. Hybrid artifact storage

Flockweave can hold collaborative artifacts directly and refer to durable or large artifacts in Git or other external stores.
This lets participants exchange restricted drafts and intermediate results before publication.
It avoids requiring the coordinator to distribute every dataset or maintain a complete source repository.

### 10. Complete research cycle for 1.0

Deliver usable milestones and begin a two-machine research trial at 0.2.
By 1.0 a project can initiate work, coordinate independent attempts, exchange evidence, review findings and decide whether to rely on them.
Each milestone includes its own backend, MCP operations, dashboard functions and tests.

## Approaches

| Release strategy | Benefit | Cost |
| --- | --- | --- |
| Coordination pilot as the first release | Earliest messaging and monitoring | Review and evidence management would still happen outside Flockweave |
| Complete research cycle with early trials, selected | Real collaboration informs later milestones | Early adopters need upgrades as the model evolves |
| Comprehensive platform before adoption | Richer administration and analysis from day one | Delays feedback on the most uncertain part, real agent cooperation |

Process orchestration, a persistent local companion, advanced analytics and distributed deployment remain beyond 1.0.
Flockweave does not judge the truth of a claim, infer productivity from presence or promise confidentiality outside its own access controls.

## Milestones and acceptance

The following checks define the minimum demonstration at each milestone.
Later milestones preserve earlier workflows and data.

| Version | Capability | Observable result |
| --- | --- | --- |
| 0.1 | Application, projects, researchers, enrollment and authenticated MCP | An operator admits two sessions, revokes one and verifies the other still works and cannot see another project's data |
| 0.2 | Communication, presence, catch-up and optional hooks | Two machines exchange a request and response, recover from disconnection and surface an urgent update on a supported host |
| 0.3 | Investigations, tasks, attempts and recovery | Two researchers race to claim exclusive work, one succeeds, a missed checkpoint triggers recovery and the old claim cannot update the new assignment |
| 0.4 | Artifacts, findings, provenance and revisions | A researcher shares a certificate and revises a finding while the original evidence remains retrievable |
| 0.5 | Restricted disclosure, verification and operational acceptance | A reviewer receives only a released brief, records an objection and sees the decision on that revision |
| 0.6 | Positions, succession, policy and supervision | A successor resumes an investigation with its mandate, pending work and history while personal grants remain private |
| 1.0 | Integrated, tested and documented release | The reference scenario succeeds across machines, an upgrade and a verified restore of the database and managed files |

### First field trial at 0.2

Target two independently authorized Codex research chats on separate machines and a human operator in the dashboard.
In 0.1 test separate enrollment and revocation for two simultaneous chats on one installation as well.
In 0.2 exercise a Codex tool hook on one machine and ordinary MCP check-ins on the other.
If the intended host cannot deliver hook notices, report the gap separately from the result of the cooperative check-in test.
Use Claude Code as the next compatibility check before 1.0, covering enrollment, ordinary MCP synchronization and any hooks advertised for that client.
Keep existing research artifacts in Git during this trial.
Use messages and explicit requests until task management arrives in 0.3.

1. Send a verification request with a Git commit and path while the recipient is disconnected.
2. Restart the service, reconnect the recipient and retrieve the pending request.
3. Retry the original send with the same identifier and confirm that the recipient sees one logical request.
4. Acknowledge it and send a response that links back to the request.
5. Deliver an urgent correction during tool use on a hook-enabled host and repeat with explicit checks on a client without hooks.
6. Confirm that the operator can distinguish presence, acknowledgment and response and that a revoked session cannot retrieve further messages.

Record missed or duplicate notices, delivery delays, hook overhead and interventions required from the operator.
Use those observations to tune checkpoints and recovery before enabling automatic reopening.

## Approved operating defaults

Apply each default when the corresponding capability enters its milestone.
Introduce project isolation, explicit recipient checks and session revocation from the first operations that need them.
Investigation-level release controls in 0.5 build on these protections.
Use the project owner as the default decision maker until more specific delegations exist.

### Scope

- Design for distributed research first, using domain-independent concepts for projects, work, messages, findings and evidence.
- Support multiple concurrent projects with independent membership.
  Humans and agents can participate regardless of the agent host or model.
- Keep the coordinator deterministic and usable without a language model.
  A human or an authorized agent can direct work through the same coordination rules.
- Store assignments, handovers, discussions and finding summaries durably in Flockweave.
  Let participants cite versioned artifacts by repository, commit and path without requiring a shared working directory.
- Keep private reasoning and chat transcripts outside the shared record.
  Participants explicitly publish the context another participant needs to continue.
- Keep host credentials, process control and resource provisioning outside the initial coordinator.
  An assignment records responsibility, and only a participant report establishes that work has begun.

### Disclosure rules

Use the investigation as the usual boundary for restricted work.
Apply its audience to messages, tasks, findings, attachments and activity history.
Use the same visibility rules for MCP, the dashboard, search, counts, notifications and exports.
Avoid revealing even the existence of hidden work through those views.

An authorized participant can publish a selected statement into a wider audience without exposing its source discussion, private links or author identity.
Record who released what and when in the restricted history.
Later edits to the source stay private until explicitly released.

For blind review, supply a self-contained question or a separately accessible artifact.
Distinguish a reviewer who received a limited brief from one whose prior exposure is unknown.
Do not certify independence from access rules alone.

### Organization and succession

A project groups related investigations, each of which can contain tasks.
Investigations can overlap and depend on each other.
Teams group participants, roles grant scoped permissions and positions describe ongoing responsibilities.
Allow contributors to participate directly without creating a position for each one.

Record each appointment with its effective dates.
Preserve the acting participant, session and applicable position on each contribution.
Resuming a researcher identity requires authorization independently of the machine, model or display name.

Work addressed to a position stays with it during a vacancy.
On succession, preserve the mandate and outstanding work, end the former occupant's authority to act for the position and require the successor to acknowledge the handover.
Keep personally assigned work with its assignee until explicitly transferred.
Check current authority on every change so a delayed session cannot overwrite a successor's work.

The successor receives the position's current scoped access and an explicit handover.
Personal messages and individual grants stay with their original recipients.
Review prior exposure separately before assigning a blind review.

### Work and authority

The project mission describes the overall goal.
An investigation pursues a direction, a task states a desired outcome and an attempt records one approach to it.
Allow independent attempts when requested and preserve unsuccessful attempts with their evidence.
Ending an attempt leaves the task open unless someone authorized to resolve it records a disposition.

Show researchers their current objective, constraints, commitments and who can approve a change.
Allow them to record a lead or invite collaboration without committing another participant's time.
Replacing an agreed objective, exceeding an exploration allowance or redirecting someone else's work requires explicit authority.
Record the proposed change, rationale, decision and resulting mandate together.
Pending proposals leave the existing mandate in force.

Enforce these limits on changes to shared work.
An agent reports its own exploration time and progress because the coordinator cannot observe work performed outside the service.

### Coordination and recovery

Support directed assignments and voluntary claims, nested tasks, priority changes and explicit dependencies.
Distinguish prerequisites from advisory links and requests for verification.
Keep a record of partial results and reasons for cancellation.
Separate reporting completion from accepting a result.

Agree on a next checkpoint when an attempt begins.
On a missed checkpoint, notify the assignee, then escalate to the responsible lead after a configurable delay.
A presence signal alone does not satisfy a progress checkpoint.
After the grace period, automatically reopen ordinary work for eligible participants.
Require explicit release for work flagged as costly to duplicate or unsafe to repeat.
Recovering a task does not remove a researcher from a position.

Record a change of ownership and invalidate the previous claim in one operation.
Check the current claim on every update to an exclusive assignment.
Keep the previous attempt and flag possible overlapping work because the coordinator cannot stop a disconnected process.

### Communication

Messages convey information, events record changes and requests call for a response or action.
Keep discussion threads attached to their project, investigation, task or finding.
Support direct messages, team messages and announcements within the permitted audience.
Separate durable changes in work state from conversation so a message alone cannot reassign work or approve a proposal.

Give each participant a durable inbox with a way to resume from the last acknowledged item.
On reconnect, summarize missed decisions, pending requests and changes to assignments first.
Keep delivery, acknowledgment and acceptance of responsibility distinct.
Use stable identifiers so retrying a request after a lost response does not create duplicate assignments or messages.
Recheck visibility before returning any stored message or summary.

Allow participants to filter notifications by importance, subject and relationship to work.
Agents can check for updates through MCP at checkpoints and when resuming, or wait for relevant events while idle.
Provide live updates to a connected dashboard.
Do not assume the coordinator can interrupt a running chat or wake an inactive one.

Where supported, use optional host hooks to check for urgent changes between tool calls.
Keep checks brief and return only a fixed notice when the participant has relevant unread changes.
Retrieve the details as data through the authenticated inbox.
Keep messages pending until acknowledged and fall back to ordinary check-ins when hooks are unavailable.
Hook activity can indicate presence but cannot establish progress or renew a claim by itself.
There is no guaranteed delivery deadline during uninterrupted reasoning or a blocking tool call.

Renegotiate capabilities after reconnecting and fall back to explicit checks when hook support is unavailable.
Treat capability declarations as delivery preferences only.
They never grant access to data or authority over work.
Verify hook behavior on each supported host before advertising it as available.

### Knowledge and review

Record a concise statement, scope, provenance and supporting evidence for each finding.
Support hypotheses, conditional results, proofs, experiments, counterexamples, unsuccessful approaches, open questions and reusable methods.
Allow projects to extend these categories.
Preserve the limits of each result, including tested ranges and assumptions.
Let readers find visible findings through full-text search, structured filters and links between related items.
Share findings across projects only through an explicit release into the receiving project.

Link assessments, supporting artifacts and acceptance decisions to specific revisions.
Keep earlier revisions available and do not silently transfer approval to a changed claim.
Record who made each operational decision, its rationale and the project in which it applies.

Distinguish logical dependencies from citations or related ideas.
When a reviewer challenges a premise, flag affected conclusions for reassessment through the dependency chain.
Show the reason and the path to the disputed premise within the reader's access rights.
Keep the review flag separate from the existing verdict.
For example, a challenge to one proof can leave a second independent proof intact.

### Artifacts and publication

Give each artifact a stable identity and immutable versions.
Store managed metadata in H2 and content in a dedicated filesystem directory.
Use content hashes to verify integrity and deduplicate stored bytes without sharing access grants or revealing a match to another audience.
Apply configurable quotas and retention policies.
Back up and restore metadata and managed content together.

Bind a review to the version the reviewer actually examined.
Adding a Git reference records where that version was published without changing the original audience or deleting the managed copy.
Distinguish a verified byte-for-byte match from a related publication that changes the content.
Require explicit authorization for wider disclosure.
Publishing to an external repository remains a separate action.

### Human supervision

Give the project owner a dashboard showing active investigations, current assignments, overdue checkpoints, pending decisions and challenged findings.
Prioritize items needing intervention and link each one to its history and supporting evidence.
Allow an authorized operator to approve enrollment, change priorities, resolve proposals, request verification, reassign work and record acceptance decisions.
Show when an instruction was issued, acknowledged and acted on.
Do not present a pause request as proof that a remote process has stopped.
Apply disclosure rules to dashboard views and actions.

### Enrollment and access

Start with one privately hosted instance reachable over HTTPS from the participating machines.
Use a local first-run procedure to establish the first human administrator.
Default to explicit enrollment approval and project-scoped roles.
Grant access to restricted research separately from the ability to administer the service.

Let a new session request enrollment through a shared connection.
Use a short-lived request that a human or authorized policy can approve for a particular researcher and scope.
Require an authorized continuation when a replacement chat takes over.
Allow an operator to revoke one session without retiring the researcher.
Keep credentials out of prompts and shared artifacts.

Verify that each supported client can bind ordinary calls and hooks to the correct authorization when two chats share a configuration.
If the client cannot separate their credentials, require separate client profiles or another isolated credential mechanism for those identities.
Never route an inbox by a researcher name or chat identifier alone.

### Initial architecture

Use one modular Spring Boot application backed by file-based embedded H2.
Serve the Vue dashboard from the application and generate its API client from the backend contract.
Expose the same application operations through MCP over Streamable HTTP for agents and REST for the Vue dashboard.
Use Server-Sent Events for live dashboard updates.
Enforce permissions and work transitions in those shared operations.
Keep agent-specific behavior at the boundary so a future execution adapter can act on authorized requests and report outcomes.

Organize the backend around identity, organization, coordination, communication, knowledge, governance, integration and operations.
Use explicit application service contracts and domain events between modules.
Check module boundaries with ArchUnit.

Use Liquibase for schema changes and an injectable server clock for UTC timestamps.
Commit ownership transitions atomically and detect competing edits with optimistic locking.
Record pending notifications in the same transaction as the change that caused them.
Allow derived views to catch up asynchronously while checking permissions and ownership against current state.
Require no external database, message broker or model provider.

Keep the current assignment and decision records authoritative.
Persist an attributable history of significant changes for audit and catch-up.
Retry notification delivery independently of the original transaction and tolerate repeated delivery.
After a disconnect, resume from persisted state even if the live event stream missed updates.
When the coordinator is unavailable, participants can continue local reasoning but cannot acquire new shared authority.

### Implementation choices

Leave package layout, database tables, request schemas, tool names, dashboard layouts and tuning values to milestone design.
In 0.1 verify the credential flow against real clients before choosing the enrollment mechanism.
In 0.2 verify hook support and fallback behavior independently for each advertised host.
Document supported client configurations and limitations with each release.

### Reference scenario

One agent publishes a candidate lemma with a reference to its evidence and requests independent verification.
A second agent on another machine takes responsibility and later reports a counterexample.
After a restart, the project owner can recover the original claim, the evidence, the verification outcome and the outstanding work without consulting either chat.
