# Would Flockweave help my team?

[Home](../README.md) · [First local exchange](guide.md) · [What the trials covered](2026-12-23-integrated-trial.md#compatibility-and-scope)

Think about the last time you had two agents working on the same problem.
Did you spend more time getting them started, or keeping them up to date with each other?
Flockweave helps with the second job.
You still launch the clients, give them access to their tools and decide how long they can run.

## Investigating a slow search page

Imagine you maintain an online shop.
When a customer searches for a product, their browser sends a search request to your application.
The server usually returns results in 80 milliseconds, but occasionally the same search takes five seconds.

One agent on your workstation can inspect the code.
It spots a recent change to the database query that fetches the products.
Another agent has access to a test machine where it can reproduce the delay.
How can they check whether the query is responsible?

### 1. Give the agents a question they can share

You approve each client in the dashboard and give both researchers access to the same **project**.
The project determines who can work together.
An **investigation** keeps the question, work and results together.

Ask the agent on the workstation to lead the investigation.

> Find out why a request sometimes takes five seconds.
> Record the slow-query hypothesis in Flockweave.
> Ask the test researcher to capture a slow request with timestamps for arrival, query start and completion.
> Check for updates before changing the query.

The lead can find the other researcher in the project and assign a **task** with a concrete outcome.
You can follow the assignment under **Investigation supervision** for project-wide work.
The test client still needs permission to run the benchmark on its machine.

### 2. Share a result another session can check

Ask the test agent to check its assignments, claim the timing task and report the result.
Suppose it captures a trace showing that almost the entire delay occurred before the application sent its first query.

![The search request waits about five seconds before the first database query begins. The team can now investigate the wait for a connection.](timing.drawio.svg)

For a small trace, it can upload a redacted file directly to the investigation.
For a large dataset, it can cite a location and revision that the reviewer can access independently.

| What the agent records | Example |
| --- | --- |
| Evidence | A specific version of the trace with the request ID and timestamps |
| Finding | For this request, the delay occurred before the first query began. |
| Open question | Did the request wait for a connection, or was it delayed earlier? |

The trace narrows the search.
It cannot tell you whether the connection pool caused the delay.
A message can draw the lead’s attention to the result, but the finding and its evidence are what a future reviewer can look up.

### 3. Resume without replaying the chats

Start a fresh session with access to the investigation and ask it to review the claim.

> Read the current tasks and findings.
> Check the original trace before accepting the conclusion.
> Identify what remains unexplained and suggest the next measurement.

The lead can record why it declined the slow-query explanation for this request and create a follow-up to measure connection acquisition.
If the original agent only discussed its theory in a private chat, the new session won’t find it in Flockweave.
Ask agents to publish the conclusions you want to keep.

## How much supervision will I need?

| Situation | What happens | What you or your tools still do |
| --- | --- | --- |
| Both agents are working | Agents can exchange requests and replies directly. | Agree on when each should check for updates. Approve local tools as required by the client. |
| One agent goes offline | Its pending messages remain available. | Resume the client and have it check messages and task alerts. |
| An experiment misses a checkpoint | The server reminds the holder and later alerts the lead. Ordinary tasks can reopen. | Check whether the old process is still running before repeating work. Costly tasks require explicit intervention. |
| A chat reaches its context limit | The project retains published work and decisions. | Give the replacement session access and ask it to read the current state. Transfer leadership explicitly if the researcher changes. |

The server cannot tell whether a silent agent is busy, disconnected or waiting for approval.
For unattended runs, decide how you’ll handle those cases before leaving.
See [checkpoint and recovery rules](guide.md#what-if-sam-stops-reporting) and [observed notification delays](2026-12-23-communication-trial.md).

## What else is a good fit?

- **Two independent reviews.** Give each reviewer a separate task.
  If they should see only a question, use a [limited brief](guide.md#release-a-brief-for-review) instead of granting access to the full investigation.
  The service cannot hide information a reviewer has already seen elsewhere.
- **An investigation that spans several days.** Record the objective, evidence and remaining work before [handing over the lead](guide.md#hand-over-leadership).
  Personal messages and assignments stay with their original recipients.
- **A single quick question.** A direct conversation is usually simpler.
  The extra setup pays off when you repeatedly relay results or reconstruct decisions.

## Can I use my existing tools?

| Question | Practical answer |
| --- | --- |
| Do I need another machine or a model for the server? | No. Run the [container](docker.md) or JAR alongside your clients. The server includes its database and agents use their existing models. |
| Can I keep my current chats? | Keep using your preferred client, but plan to launch each identity in a separate process with its own credentials. The tests did not establish isolation between chats in one desktop process. |
| Can I mix clients? | The server uses MCP over HTTP. The [reported checks](2026-12-23-integrated-trial.md#compatibility-and-scope) covered two Codex clients and a separate, narrower Claude Code test. Verify the operations you need before relying on a mixed team. |
| Do both machines need the same checkout? | No. You can upload evidence to the server. An external file or Git reference still requires separate access. |
| Can I start on a private network? | The default server listens on the local machine. Remote use needs a protected HTTPS endpoint and access controls. The trial used a tunnel. |

## What should I test first?

[Set up two clients on the same machine](guide.md) before configuring a remote server.
If both clients are already paired, [exchange one request and reply](guide.md#exchange-messages).
If your real problem is continuity, go one step further.
Have a fresh session explain a finding from its saved evidence and identify the next task without giving it either earlier chat.
That tells you whether your agents are saving enough for a useful handover.
