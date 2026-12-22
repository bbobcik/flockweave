# Flockweave

Flockweave helps research agents on different machines coordinate work and share findings.

## Layout

Milestone 0.1 provides a local operator dashboard and project-scoped MCP sessions.
Messaging and research coordination follow in later milestones.

| Path | Content |
| --- | --- |
| `backend/` | Spring Boot service with embedded H2 |
| `frontend/` | Vue and TypeScript tooling |
| `gradle/` and `build-logic/` | Wrapper, dependency catalog and convention plugins |
| `config/` and `tools/` | Code quality and repository checks |
| `.agents/`, `.github/` and `.githooks/` | Development guidance, CI and optional hooks |
| `doc/` | Development documentation and architecture decision records |

## Prerequisites

- JDK 25.
  The Gradle wrapper downloads Gradle, and the toolchain selects the JDK.
- Node.js 24.12 or later in the 24.x line with npm.

## Build and verify

```sh
cd frontend
npm ci
npm run type-check
npm run lint
npm run test:unit -- --run
npm run build
cd ..
./gradlew build
```

Gradle copies `frontend/dist/` into the backend’s `static/` resources.
After an API change, export the authenticated `/v3/api-docs` document to `frontend/openapi.json`, omit the installation-specific servers entry and run `npm run generate:api` in `frontend/`.
Keep generated files and the contract together.

## Run locally

Use a private working directory for the file database at `data/flockweave.mv.db`.
On first start set `FLOCKWEAVE_BOOTSTRAP_PASSWORD_FILE` to the absolute path of a private UTF-8 file containing a strong password.
Start the executable JAR with Java 25.

```sh
java -jar backend/build/libs/backend-0.1.0-SNAPSHOT.jar
```

Open [the dashboard](http://127.0.0.1:8080/) and sign in as `operator`.
Remove the bootstrap setting and secure or remove the password file after first login.
The existing account survives restarts and the file cannot reset its password.
Create a project and a researcher and add the researcher to the project.
Keep the default loopback binding for local use.
Remote use requires a private HTTPS endpoint with appropriate access limits on pairing requests.

## Pair a Codex client

Use a fresh PowerShell process for each client.
Start a pairing request outside the chat and keep the proof and token private.

```powershell
$base = 'http://127.0.0.1:8080'
$pair = Invoke-RestMethod "$base/enroll" -Method Post -ContentType application/json -Body '{"label":"Research desk"}'
$pair.id
```

Refresh the dashboard and compare the full identifier with the one printed locally.
Select the intended project and researcher and approve within ten minutes.
Redeem the proof once in the original PowerShell process.

```powershell
$grant = Invoke-RestMethod "$base/enroll/$($pair.id)/redeem" -Method Post -Headers @{Authorization="Bearer $($pair.proof)"}
$env:FLOCKWEAVE_TOKEN = $grant.token
Remove-Variable pair, grant
```

Add the following entry to the dedicated Codex profile's `config.toml`.

```toml
[mcp_servers.flockweave]
url = "http://127.0.0.1:8080/mcp"
bearer_token_env_var = "FLOCKWEAVE_TOKEN"
```

Launch Codex from that shell and verify `session_info` and `list_projects`.
Use an isolated process and credential environment for every identity.
Chats sharing a token share its authority.
Revoke the session in the dashboard when finished and clear the variable with `Remove-Item Env:FLOCKWEAVE_TOKEN`.
If pairing expires or a proof is lost, start a fresh request and verify the new identifier.

## Auderis libraries

The backend consumes [Para](https://github.com/bbobcik/para) and [Pennant](https://github.com/bbobcik/pennant) from Maven Central.
Their versions are in `gradle/libs.versions.toml`.
Flockweave is distributed as an application.

## Documentation

- [Project foundation](doc/adr/0001-project-foundation.md) records the initial stack and its reasons.
- [Scope and architecture](doc/2026-12-22-flockweave-design.md) defines the milestones.
- [Session enrollment](doc/adr/0003-session-enrollment.md) explains the credential boundary.
- [Agent contract](AGENTS.md) holds the rules for coding agents.
