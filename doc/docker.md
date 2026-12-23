# Run Flockweave with Docker Compose

[Home](../README.md) · [Connect your agents](guide.md#create-a-project) · [Build and release images](container-releases.md)

Use Docker Engine with Linux AMD64 containers and Docker Compose v2 or later.
One container serves the dashboard and MCP endpoint.
A named volume keeps the database and evidence across container replacements.

## Start the server

Use a private working directory containing [compose.yaml](../compose.yaml).
The default Compose file pulls `bbobcik/flockweave:latest` from Docker Hub.
**Until the first image is published**, [build the image locally](container-releases.md#build-locally) and follow the local image instructions there.

```sh
docker compose up -d --wait
docker compose logs flockweave
```

Look for **Initial password for operator** in the first startup output.
Open [the dashboard](http://127.0.0.1:8080/), sign in as `operator` and replace the temporary password.
Use a different password with at least 12 characters and at most 72 UTF-8 bytes.
Sign in again with your new password to [create a project and connect two agents](guide.md#create-a-project).

Only the first container that creates the account prints the generated password.
Anyone who sees the logs before you replace it can claim the account.
Keep logs private and complete setup before sharing access.
A restart retains the password and any pending change requirement.
Recreating the container can discard its logs, so finish setup before replacing it.

## Choose a version and storage location

Copy [the environment example](../.env.example) to `.env` beside the Compose file if you want to change defaults.
Keep the same Compose project name and working directory across upgrades to reuse the named volume.

| Setting | Default | When to change it |
| --- | --- | --- |
| `FLOCKWEAVE_IMAGE` | `bbobcik/flockweave` | Choose `ghcr.io/bbobcik/flockweave` for GitHub Container Registry. |
| `FLOCKWEAVE_VERSION` | `latest` | Pin a published version such as `1.0.0`, or follow a major or minor series. |
| `FLOCKWEAVE_BIND` | `127.0.0.1` | Change the Docker host binding only after securing remote access. |
| `FLOCKWEAVE_PORT` | `8080` | Select a free host port and adjust the dashboard and MCP URLs. |
| `FLOCKWEAVE_DATA` | `flockweave-data` | Use a path such as `./storage` for a host directory instead of the named volume. |
| `FLOCKWEAVE_BACKUPS` | `./backups` | Choose a private host directory outside the data mount. |

The image runs as UID and GID 1000.
On Linux, pre-create any bind directories with read and write access for that identity.
Use private permissions, for example `mkdir -m 700 storage` as UID 1000.
If your account has another UID, arrange ownership or a directory ACL before starting.
Avoid world-writable storage.
A different data path starts a separate installation.
It does not migrate your project.

Inside the container, Java listens on port 8080 and stores its files in `/var/lib/flockweave/data`.
Docker publishes the port only on the host’s loopback interface by default.
For remote agents, use a protected HTTPS endpoint and limit access to enrollment requests.
Changing the binding alone does not provide TLS.

## Supply an initial password instead

For automated deployment, create a private UTF-8 file outside the repository and mount it as a Compose secret.
Save this example as `compose.override.yaml` beside the Compose file and adjust the source path.

```yaml
services:
  flockweave:
    secrets: [operator_password]
    environment:
      FLOCKWEAVE_BOOTSTRAP_PASSWORD_FILE: /run/secrets/operator_password
secrets:
  operator_password:
    file: /private/path/operator-password.txt
```

Ensure UID 1000 can read the mounted secret.
A supplied password takes precedence over generation and needs no mandatory change.
An invalid file prevents initial setup.
Neither method resets an existing account.
After the first successful login, remove the override and secure the source file.

## Back up and restore

The following commands use a POSIX shell and the default storage layout.
Create the private backup directory before the first backup.
Use the directory from your configuration if you changed it.

```sh
mkdir -p -m 700 backups
docker compose stop flockweave
docker compose run --rm maintenance backup
docker compose start flockweave
```

The maintenance service has no network access.
Only this service mounts the backup directory at `/backups`.
The command prints the timestamped ZIP filename.
Keep an off-host copy and protect it like the live database.

For a recovery rehearsal, use a **new Compose project** and a different host port.
The example assumes the default named volume and an unused project name.
If you use a data bind mount, first set `FLOCKWEAVE_DATA` to a new empty directory writable by UID 1000.
Use the original backup directory, and substitute the filename printed by the backup command.

```sh
docker compose -p flockweave-recovery run --rm maintenance restore flockweave-20261223-041530Z.zip
FLOCKWEAVE_PORT=8081 docker compose -p flockweave-recovery up -d --wait
```

Inspect the restored dashboard on port 8081.
Check the project, a known finding and its evidence before switching clients.
The original volume remains available.
A restore refuses a nonempty data directory and verifies the archive before installing files.
On failure, preserve the original, check the error and retry from a trusted copy into a fresh destination.

### Recovery precautions

- Stop all writers before copying files.
  The ZIP contains the default H2 database, managed evidence files and a SHA-256 manifest.
  The checksum detects corruption, but anyone able to replace the entire ZIP can also replace the manifest.
  Restore only trusted archives and allow space for the extracted files.
- Keep the restored instance isolated until you reconcile credentials and revocations made since the backup.
  Check the port and any automatic Compose overrides before starting it.
- For custom database or evidence locations, take a consistent offline copy of both paths instead.
  The utility cannot discover every configuration override or recover files already missing at backup time.

## Upgrade without losing the previous installation

Make a verified backup and record the current image version before changing tags.
With the new version selected, run `docker compose pull flockweave` and `docker compose up -d --wait`.
Keep the data volume.
If you must roll back a database migration, restore the pre-upgrade backup into fresh storage and use the matching prior image.
Avoid `docker compose down -v` on an installation you intend to keep.
