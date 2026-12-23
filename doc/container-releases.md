# Build and release the container image

[Run with Compose](docker.md) · [Publication workflow](../.github/workflows/images.yml) · [Tag rules](../tools/image-release.mts)

## Build locally

From the repository root, [build the dashboard and executable JAR](guide.md#build-and-verify).
The Dockerfile copies the packaged application and license into a Linux AMD64 Eclipse Temurin Java 25 JRE image.
Use the version in [gradle.properties](../gradle.properties).
These POSIX shell commands build and run a local tag without contacting a publication target.

```sh
version=$(sed -n 's/^version=//p' gradle.properties)
docker build --platform linux/amd64 --build-arg VERSION="$version" -t flockweave-local:dev .
export FLOCKWEAVE_IMAGE=flockweave-local FLOCKWEAVE_VERSION=dev
docker compose up -d --pull never --wait
docker compose logs flockweave
```

Keep these variables set for subsequent Compose commands, including backup and restore.
Alternatively put the two overrides in a private `.env` file.
Follow [first sign-in](docker.md#start-the-server).
The release workflow builds its own image from the released source.

## Prepare the registries once

You can keep signing in to Docker through GitHub.
That sign-in identifies you in the browser.
The release workflow needs a separate Docker token to push images while you are offline.
You can push the source and run ordinary CI before configuring either registry.

### Prepare GitHub

1. In the [repository environments](https://github.com/bbobcik/flockweave/settings/environments), select **New environment** and name it `release`.
2. Under **Deployment branches and tags**, restrict deployment to trusted release tags.
   For example, allow the tag pattern `v*` if every release uses the `v` prefix.
   Limit who can create those tags and publish releases.
3. Under **Environment variables**, add `DOCKERHUB_USERNAME` with the value `bbobcik`.
   Leave this page open for the token.

If you cannot see Environments, check your repository administration rights and [plan and visibility requirements](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments).

### Connect Docker Hub

1. Sign in to [Docker Hub](https://hub.docker.com/) with GitHub and confirm the Docker ID is `bbobcik`.
   Under **Repositories**, create `flockweave` in that namespace with public visibility.
2. In [Docker Home](https://app.docker.com/), open your avatar menu and select **Account settings → Personal access tokens → Generate new token**.
   Verify your email if prompted.
3. Name the token `flockweave-github-actions`, choose an expiration date and grant repository read and write access.
   Leave delete and Cloud Sandboxes access disabled.
4. Docker displays the [token](https://docs.docker.com/security/access-tokens/personal-access-tokens/) once.
   Copy it directly to **Environment secrets → Add environment secret** in the GitHub `release` environment under the name `DOCKERHUB_TOKEN`.
   Keep it out of Git, build arguments, workflow variables and chat.
5. Schedule a reminder before expiry.
   To rotate the token, create a replacement, update the secret and revoke the old token in Docker.

### GitHub Container Registry

The workflow requests `packages: write` and uses the short-lived [GitHub Actions token](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-container-registry).
You do not need to create a personal GitHub token.
If the package already exists, grant this repository Actions access to it.

## What triggers a publication?

Publishing a GitHub release triggers the workflow, including published prereleases.
A draft or a tag push by itself does not.
Use a semantic version matching Gradle exactly, with an optional leading `v` on the Git tag.
For example, tag `v1.2.3` requires `version=1.2.3`.
Docker tags here exclude build metadata such as `+local`.

The build job tests the tag rules, dashboard and backend and starts a disposable Compose installation to check health.
It exports a single AMD64 image with a checksum.
Both publishing jobs load that artifact and use the same local image ID.
The two jobs run independently, with publication serialized within each registry.

| Release | Exact tag | Moving tags eligible to advance |
| --- | --- | --- |
| Stable `v1.2.3` | `1.2.3` | `1.2`, `1`, `latest` |
| Later maintenance release `v1.1.9` | `1.1.9` | `1.1` if newer in that series |
| Prerelease `v1.3.0-rc.1` | `1.3.0-rc.1` | None |

A prerelease flag on GitHub also suppresses moving tags.
Use a distinct prerelease suffix so the final release has a fresh exact tag.
The workflow refuses conflicting exact tags and skips older or equal versions for moving tags.
Restrict other writers because these checks cannot prevent simultaneous manual changes at the registry.

## Verify and recover

After the first successful publication, open the GitHub container package and check **Package settings**.
New packages default to private.
Only [change the visibility to public](https://docs.github.com/en/packages/learn-github-packages/configuring-a-packages-access-control-and-visibility) when ready for anonymous pulls.
GitHub does not allow reversing that change.
Verify anonymous pulls of the exact version from both `docker.io/bbobcik/flockweave` and `ghcr.io/bbobcik/flockweave`.
Check that the image starts and that the version and revision labels match the release.

If one registry fails, the other may already have advanced.
Inspect the failed step, correct access or connectivity, then rerun the failed job while the seven-day image artifact is still available.
Matching tags are skipped.
If an exact tag conflicts, investigate the existing content and use a new version for a different build.
Keep the original release source available to recipients.

To test version handling locally without credentials, run `node --test tools/image-release.test.mts` with Node.js 24.12 or later in the 24.x line.
The tests simulate registry responses and never push images.
