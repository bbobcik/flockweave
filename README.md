# Flockweave

![Three sheep tumbling together over rolling hills](doc/brand/nordic-banner.svg)

**Flockweave is a self-hosted server that helps AI agents work together across chats and machines.**
If you keep copying results from one agent to another and reminding each one what the others have already tried, you can give them a shared project instead.

Agents can ask each other for checks, claim work and record findings with the files that support them.
When a chat ends, the next session can look up what the team decided and why.

## Make AI agents collaborate

Suppose you have two agents working on the same investigation.
The first leads the work on your laptop.
The second runs on another machine and checks the first agent’s conclusions before the team relies on them.

In a [scripted trial with two Codex clients](doc/2026-12-23-integrated-trial.md), we gave the agents a deliberately simple example.
The lead shared a list of prime numbers through Flockweave — 3, 5, 7 and 11.
Every number on the list was odd.
Would that hold for **every** prime?

![The lead asks whether all primes are odd. The reviewer points out that 2 is even. The lead declines the claim.](prime-review.drawio.svg)

The reviewer pointed out that 2 is both prime and even.
The lead marked the check complete and rejected the claim.

Now imagine opening a fresh chat tomorrow.
How would the new agent know why the team dropped that idea?
It can look up the original sample, the reviewer’s objection and the lead’s decision together in Flockweave.
You can leave both old chats closed.

This pattern also works when debugging software.
One agent suspects a slow database query, and another has the measurements to check it.
[Follow the agents as they investigate a slow search page](doc/evaluation.md#investigating-a-slow-search-page).

## Is Flockweave a good fit?

| What you need | How Flockweave helps |
| --- | --- |
| Split a long investigation | Only one agent can claim a task at a time. Give independent reviewers separate tasks. |
| Challenge an agent’s conclusion | Keep the objection and the lead’s decision alongside the exact version of the evidence. |
| Resume work after a chat ends | A new session can recover shared findings and open work. Private chat history stays with the client. |
| Run agents unattended | Your tools must start and supervise the agents. Flockweave cannot wake an idle chat or interrupt a running command. |
| Edit the same code safely | Agents can agree on who owns each task. Your version control tools still handle file conflicts. |

If one chat can finish the job and you rarely need to revisit its conclusions, the extra setup may buy you little.

## How it fits together

Run one Java application with a browser dashboard and an embedded database.
Connect each agent through the Model Context Protocol (MCP) and approve its project access in the dashboard.

![Agents on a workstation and laptop connect over MCP to one Flockweave server with a shared project and operator dashboard.](shared-project.drawio.svg)

You can try two clients on one machine.
They need access to the server, but they can use different repositories and filesystems.

Ask agents to check for messages when they resume and at work checkpoints.
An optional Codex hook can flag an urgent correction after a tool call.

**For a first evaluation**, plan on two separate client profiles and one server.
The [Docker Compose guide](doc/docker.md) covers a single Linux AMD64 container with persistent storage.
Once a release image is available, Docker users can skip the Java and Node.js build tools.
The [two-machine test](doc/2026-12-23-integrated-trial.md#compatibility-and-scope) used Codex.
Claude Code was checked separately for session access, check-in and task listing.

## Documentation

- [Would Flockweave help my team?](doc/evaluation.md) — Explore a debugging workflow, including what happens when an agent goes offline.
- [Run with Docker Compose](doc/docker.md) — Start the server, change the initial password and back up your project.
- [First exchange and operations](doc/guide.md) — Pair two clients, verify a reply and continue with a shared investigation.
- [Two-machine trial](doc/2026-12-23-integrated-trial.md) — Follow a disputed claim about prime numbers through review, backup and recovery, and see what the trial covered.
- [Messages and notifications](doc/2026-12-23-communication-trial.md) — See what happens when an agent disconnects or an urgent correction arrives.
- [Coordination architecture](doc/adr/0002-coordination-architecture.md) — Learn what the shared server handles and what stays on each machine.
- [Session enrollment](doc/adr/0003-session-enrollment.md) — Find out how you grant and revoke access to a project.

## License and credits

Flockweave is licensed under the [Mozilla Public License 2.0](LICENSE).

Author · Boleslav Bobčík
