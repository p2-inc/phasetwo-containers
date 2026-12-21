# Phase Two Keycloak Docker image

<!-- phasetwo:banner:start - managed by p2-inc/shared-github-actions, edit there -->
[![license](https://img.shields.io/badge/license-ELv2-blue)](COPYING) [![docs](https://img.shields.io/badge/docs-phasetwo.io-blue)](https://phasetwo.io/docs/getting-started/)

📚 [Documentation](https://phasetwo.io/docs/getting-started/) • 🚀 [Hosted Keycloak](https://dash.phasetwo.io/?utm_source=github&utm_medium=readme&utm_campaign=phasetwo-containers) • 🤖 [Keycloak Skills](https://github.com/p2-inc/keycloak-skills) • 💬 [Support](mailto:support@phasetwo.io)

> [!TIP]
> **Run this in our cloud, no setup needed.** Phase Two hosts Keycloak with all of our extensions built in. [Try it free with your own cluster →](https://dash.phasetwo.io/?utm_source=github&utm_medium=readme&utm_campaign=phasetwo-containers)
>
> **Using a coding agent?** Add the Phase Two Keycloak skills ([launch post](https://phasetwo.io/blog/keycloak-skills-mcp-launch)) to Claude Code, Cursor or Codex so your agent can set up passwordless login, SSO, organizations and clusters for you:
>
> ```sh
> # Install the skills (connects to our hosted MCP server)
> claude plugin marketplace add p2-inc/keycloak-skills
> claude plugin install phasetwo@keycloak-skills
> # Or connect to the MCP server directly
> claude mcp add --transport http keycloak https://mcp.phasetwo.io/mcp
> ```
<!-- phasetwo:banner:end -->

Builds the Phase Two Keycloak Docker image, `quay.io/phasetwo/phasetwo-keycloak`,
that backs the Phase Two self-serve clusters, shared and dedicated. It also
builds `quay.io/phasetwo/phasetwo-cluster`, the variant those clusters run (see
[`cluster/`](cluster/)).

Keycloak itself is built from source from
[`p2-inc/keycloak`](https://github.com/p2-inc/keycloak), branch
`<version>_crdb`: the upstream tag plus one commit that adds CockroachDB support.
Those branches are produced by
[`p2-inc/keycloak-release`](https://github.com/p2-inc/keycloak-release), which
polls upstream for new tags.

## Extensions

This distribution contains the following extensions:

| Component               | Repository                                                    | Description                                                                               |
| ----------------------- | ------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| Organizations           | https://github.com/p2-inc/keycloak-orgs                       | Multi-tenant organization entities, resources and APIs.                                   |
| Themes                  | https://github.com/p2-inc/keycloak-themes                     | Login, email and admin theme customization via realm attributes, without deploying an extension. Ships the `phasetwo-ui` theme, which also carries the admin console customizations. |
| Events                  | https://github.com/p2-inc/keycloak-events                     | Event listener implementations, including webhooks.                                       |
| Magic Link              | https://github.com/p2-inc/keycloak-magic-link                 | Magic link authentication, as an authenticator or a REST resource.                        |
| Atomic Auth Flows       | https://github.com/p2-inc/keycloak-atomic-auth-flows          | Create and modify authentication flows in a single API call.                              |
| SCIM Server             | https://github.com/p2-inc/keycloak-scim-server                 | SCIM 2.0 user and group provisioning.                                                     |
| Admin Portal            | https://github.com/p2-inc/phasetwo-admin-portal               | Self-management UI for users' accounts and organizations.                                 |
| IdP Wizards             | https://github.com/p2-inc/idp-wizard                          | Identity provider setup wizards for SSO admins and organization owners.                   |
| User Migration          | https://github.com/daniel-frak/keycloak-user-migration        | User migration storage provider and API client.                                           |
| Apple Identity Provider | https://github.com/klausbetz/apple-identity-provider-keycloak | Sign in with Apple for web-based and native applications (via token exchange).            |

The Phase Two extensions are pinned in `libs/pom.xml` and resolved from Maven
Central. The two third-party ones are prebuilt jars checked into `libs/ext/`.
`libs/internal/` adds two image-specific providers: a version provider (startup
banner, version info in the admin console, and the [usage stats](#stats-collection))
and an MDC filter that adds the realm to log lines. See
[`libs/README.md`](libs/README.md).

> **Upgrading from an image before 26.8.0:** the prebuilt `phasetwo-admin-ui`
> jar and its `phasetwo.v2` admin theme have been removed. Realms whose admin
> theme is `phasetwo.v2` must be changed to `phasetwo-ui` (*Realm Settings →
> Themes*), or they fall back to the server default.

## Differences from upstream Keycloak

### Build-time options

The image is pre-augmented (`kc.sh build`), so it can start with
`start --optimized`. These are baked in:

- `KC_FEATURES=preview`
- `--spi-email-template-provider=freemarker-plus-mustache` and
  `--spi-email-template-freemarker-plus-mustache-enabled=true`
- `--spi-theme-cache-themes=false`

Changing a build-time option at runtime (for example `KC_FEATURES`) makes a
plain `start` re-augment on boot, and `start --optimized` ignore it.

### Runtime defaults

- `KC_HEALTH_ENABLED=true` and `KC_METRICS_ENABLED=true`: health and metrics on
  port 9000.
- `KC_HTTP_ENABLED=false`: plaintext HTTP is off. Set it to `true` for local
  testing, or where TLS terminates in a sidecar.

Ports exposed: `8080` (HTTP), `8443` (HTTPS), `9000` (management).

### Cache

This packages a `cache-ispn-jdbc-ping.xml` for setting up Infinispan/JGroups discovery via the `JDBC` ping protocol. To use it, set the environment variable `KC_CACHE_CONFIG_FILE: cache-ispn-jdbc-ping.xml`.

### CockroachDB

The CockroachDB JDBC driver ships in `/opt/keycloak/providers/`. If you build a
custom image from this one, copy it across to the target image. To run on
CockroachDB:

- Set `KC_DB=cockroach`.
- If you use `KC_DB_URL`, it has the format `jdbc:cockroachdb://...` rather than
  `postgres`. This also matters if you configure JGroups `JDBC_PING`.
- You **must** set `useCockroachMetadata=true` in `KC_DB_URL_PROPERTIES`.

`docker-compose.yml` has a working configuration.

## Versioning

Format is `<keycloak-version>.<build-timestamp>`, e.g. `26.8.3.1797620458`.

Rolling tags are also published, each pointing at the newest build on that line:

- `latest`: newest build of any version
- `26`: newest `26.x.y`
- `26.8`: newest `26.8.y`
- `26.8.3`: newest build of Keycloak 26.8.3

`quay.io/phasetwo/phasetwo-cluster` gets the same tags, and each release is
tagged `v<keycloak-version>.<build-timestamp>` in this repository. Pin
`<keycloak-version>.<build-timestamp>` for reproducible deployments.

### Bumping Keycloak

**`<keycloak.version>` in `libs/pom.xml` is the only place the Keycloak version is
set.** Everything on the build and release path derives from it:

| Consumer | What it takes from the pom |
|---|---|
| `scripts/build-keycloak.sh` | the version to build, and the `<version>_crdb` branch to check out |
| `.github/actions/keycloak-artifacts` | the same, plus the branch head sha for the build cache key |
| `libs/` | the `org.keycloak:*` artifacts to compile against |
| `.github/workflows/release.yml` | the published image tags (`26`, `26.8`, `26.8.0`, `26.8.0.<ts>`), and the `p2-inc/keycloak` default branch it moves to `<version>_crdb` |
| `.github/workflows/verify.yml` | the version the built image must report from `kc.sh --version` |

So a Keycloak bump is one edit. If you are adding another consumer, read the
version from the pom rather than hardcoding it.

The bump cannot build until `p2-inc/keycloak` has a `<version>_crdb` branch.
`keycloak-release` creates it, usually within six hours of the upstream tag; if
it has not, its README covers running the port by hand. Until then CI fails with
`no branch <version>_crdb in p2-inc/keycloak`.

### Bumping extensions

Phase Two extension versions are properties in `libs/pom.xml`. On every PR,
`verify.yml` checks that each pinned `io.phasetwo*` version is already on Maven
Central, and fails on any SNAPSHOT, so an extension PR has to be merged and
released before the bump that uses it can build. `component-pr-digest.yml` comments
on the PR with the PRs that shipped in each bumped component between the old
and new versions.

To list available updates (after `scripts/build-keycloak.sh`, which installs the
Keycloak artifacts the build resolves against):

```bash
cd libs/
mvn versions:display-dependency-updates
```

The third-party jars in `libs/ext/` are not covered by that: check their GitHub
releases and replace the jar.

> This was not always true, and it caused a bad release. Until October 2026
> `release.yml` carried its own copy:
>
> ```yaml
> env:
>   # Version 26.6.7
>   VERSION_MAJOR: 26
>   VERSION_SUBMAJOR: 6
>   VERSION_MINOR: 7
> ```
>
> The 26.8.0 bump updated `libs/pom.xml` but not that block, so a Keycloak 26.8.0
> image was published as `26.6.7.1790853332` — and because the build-stamped tag
> drives the whole tag set, it also overwrote `26.6.7`, `26.6`, `26` and `latest`.
> Anyone pinned to `26.6.7` was silently moved onto a different Keycloak minor.
> The image itself was correct throughout; only the label was wrong.
>
> `release.yml` now reads the pom and refuses to publish unless the value is a
> plain `MAJOR.MINOR.PATCH`. Keep it that way: these tags are public and
> effectively permanent, and a mislabelled one is expensive to unwind.

## Building

### Prerequisite: build Keycloak from source

The Keycloak versions this image tracks are tagged upstream but **not
published** — no jars on Maven Central, no image on quay.io. So Keycloak has
to be built from source before either `libs/` or the image can be built:

```bash
scripts/build-keycloak.sh            # version comes from libs/pom.xml
```

That builds `p2-inc/keycloak` branch `<version>_crdb` (the upstream tag plus
the CockroachDB patches), `mvn install`s the reactor into your `~/.m2`, and
stages a build context in `.keycloak-build/out`:

```
dist/keycloak-<version>.tar.gz      the server distribution (stage 2's base)
dist/cockroachdb-jdbc-driver-*.jar  CRDB driver, carried by the fork
m2/repository/org/keycloak/**       artifacts libs/ compiles against
```

The script is safe to re-run: it resolves the branch head with `git ls-remote`
and no-ops if that commit is already installed, so it costs a couple of
seconds on every build but the first. Pass a version explicitly
(`scripts/build-keycloak.sh 26.6.6`) to build something other than what
`libs/pom.xml` pins, and `--help` for the rest.

Everything it produces is architecture-independent (JVM-mode Quarkus), so one
build serves x86 and arm laptops as well as both `linux/amd64` and
`linux/arm64` image builds.

In CI this is the `.github/actions/keycloak-artifacts` composite action, which
wraps the same script in an `actions/cache` keyed on the CRDB branch head —
only a Keycloak version bump pays the build cost.

The script has its own test suite:

```bash
scripts/test-build-keycloak.sh        # ~8s; -v to dump output for failures
```

It runs the real script against a fake upstream git repository whose `mvnw` is
a stub, so branch resolution, cloning, fetching, staging, the stamp, the
cache-restore path, the JDK search and every error path are exercised in
seconds without a Keycloak build. It touches nothing outside a temp dir — not
your `~/.m2`, not `.keycloak-build/`. CI runs it on every PR.

#### Equivalence with the `keycloak-crdb` image

Stage 2 used to start `FROM quay.io/phasetwo/keycloak-crdb`, whose own
Dockerfile (`quarkus/container/Dockerfile` in the fork) does exactly four
things to the distribution: unpack the tarball to `/opt/keycloak`, create
`data/`, drop the CockroachDB JDBC driver into `providers/` as
`io.cockroachdb.jdbc.cockroachdb-jdbc-driver-<v>.jar`, and `chmod -R g+rwX`.
Stage 2 now performs the same four steps directly. Everything else in that
Dockerfile builds a UBI9-micro runtime (`ubi-null.sh`, the `1000:0` user, the
UBI package set) that this repo's Wolfi runtime stage has always discarded —
it only ever copied `/opt/keycloak` across.

That was verified by diffing a locally built 26.6.4 distribution against the
published `quay.io/phasetwo/keycloak-crdb:26.6.4` image:

- identical file sets (495 files), and the CRDB driver jar is byte-identical;
- 437 of 474 jars content-identical (per-entry CRC), the remainder being the
  35 locally rebuilt `org.keycloak.*` jars — where every `.class` entry is
  byte-identical and only `MANIFEST.MF` (builder OS, JDK patch level, SCM
  revision) and `keycloak-version.properties` (build timestamp) differ;
- all non-jar files byte-identical except three Quarkus classpath metadata
  files, which encode the brotli artifact name below and are regenerated by
  stage 2's `kc.sh build` anyway. No builder-local paths are embedded.

Two build-host sensitivities are worth knowing about:

**JDK.** Keycloak is built on JDK 21 and its jars record `Build-Jdk-Spec: 21`.
Building with a newer JDK succeeds but emits different bytecode, so the script
looks for a JDK 21 rather than trusting `JAVA_HOME` — version managers like
jenv point it at the newest install. Override with `KEYCLOAK_JAVA_HOME`.

**brotli4j native.** The distribution embeds one platform-specific jar,
`com.aayushatharva.brotli4j.native-*`, selected by OS-activated profiles in
brotli4j's own pom (so it cannot be overridden from the command line). CI
builds on Linux/x86_64 and therefore stages `native-linux-x86_64`, matching
every published image. A build on an arm Mac stages `native-osx-aarch64`
instead, so brotli compression is unavailable in locally built images —
harmless for local testing, and note the published arm64 images have always
carried the x86_64 native for the same reason.

### Building the image

The Maven build of the `libs/` project is performed inside the `Dockerfile`
itself, so a single `docker build` command produces the final image — no
host-side JDK or Maven install required. The Keycloak artifacts staged above
are passed in as a named build context:

```bash
docker buildx build --build-context keycloak=.keycloak-build/out \
    -t quay.io/phasetwo/phasetwo-keycloak:$VERSION .
```

or via compose, which defaults the context to `./.keycloak-build/out`:

```bash
docker compose build keycloak
```

If that context is missing or empty the build fails with a pointer back to
`scripts/build-keycloak.sh`, rather than silently resolving a different
Keycloak from Central.

The build uses three stages:

1. `libs-builder` — a `maven:3.9-eclipse-temurin-21` stage that runs
   `mvn clean package` against `libs/` to produce the bundled provider jars.
   It is pinned to `$BUILDPLATFORM` so multi-arch builds are not slowed by
   qemu emulation, and uses a BuildKit `--mount=type=cache` for `~/.m2`.
2. `keycloak-builder` — unpacks the source-built server distribution from
   the `keycloak` build context onto `eclipse-temurin:21-jdk`, adds the
   CockroachDB JDBC driver, copies the jars (from stage 1 and from
   `libs/ext/`) into `/opt/keycloak/providers/` and runs `kc.sh build` to
   pre-augment Quarkus. This previously started `FROM
   quay.io/phasetwo/keycloak-crdb`, which only works for versions that were
   actually imaged.
3. Final runtime — based on `cgr.dev/chainguard/wolfi-base`, carries only
   the augmented `/opt/keycloak` tree across from stage 2, installs an
   OpenJDK 21 JRE + bash + CA bundle, and runs as a non-root user. See
   [Security](#security) below.

### Building against a local SNAPSHOT (`host-m2`)

If you are iterating on a Phase Two extension (`keycloak-orgs`,
`keycloak-themes`, etc.) and have installed a SNAPSHOT to your host
`~/.m2`, you can expose that repository to the in-Dockerfile Maven
build via the optional `host-m2` named build context. With no override,
the Dockerfile resolves `host-m2` to an inline empty `FROM scratch`
stage, so CI behavior is unchanged.

**With `docker build`:**

```bash
# Default — host-m2 is empty, extensions come from Maven Central
docker buildx build --build-context keycloak=.keycloak-build/out .

# Override — overlay your host's m2 repo onto the build cache
docker buildx build --build-context keycloak=.keycloak-build/out \
    --build-context host-m2=$HOME/.m2 .
```

**With `docker compose`:** the compose file picks the override up from
the `HOST_M2` env var:

```bash
HOST_M2=$HOME/.m2 docker compose build keycloak
```

BuildKit transfers the entire `host-m2` context into its filesystem
before the build runs, so a large `~/.m2` (multiple GB) can be slow
and may exhaust Docker Desktop's disk. For faster iteration, stage
only the SNAPSHOTs you need:

```bash
mkdir -p /tmp/scoped-m2/repository/io/phasetwo/keycloak
cp -r ~/.m2/repository/io/phasetwo/keycloak/keycloak-orgs \
      /tmp/scoped-m2/repository/io/phasetwo/keycloak/

HOST_M2=/tmp/scoped-m2 docker compose build keycloak
# or:
docker buildx build --build-context keycloak=.keycloak-build/out \
    --build-context host-m2=/tmp/scoped-m2 .
```

The Dockerfile uses `cp -rf` to overlay `host-m2` onto its m2 cache,
so a freshly-installed SNAPSHOT on the host always wins over a stale
copy in the BuildKit cache mount. Released artifacts are unaffected
because the overlay only contains what's in your staged directory.

## Local testing

```bash
scripts/build-keycloak.sh
docker compose build
docker compose up
```

This uses the local `docker-compose.yml` to rebuild the `keycloak` image and start the supporting services. Keycloak is at <http://localhost:8080/auth/> (admin / admin). When you are done, stop the stack with `docker compose down`.

The default compose stack starts `cockroach` and `keycloak` only. The `caddy` reverse proxy is behind the `public-proxy` profile so local testing does not try to issue a public TLS certificate.

```bash
# optional reverse proxy for local HTTP testing
docker compose --profile public-proxy up

# optional public HTTPS endpoint
CADDY_FROM=https://your-hostname:443 docker compose --profile public-proxy up
```

After a Keycloak bump, re-run `scripts/build-keycloak.sh` (it detects the new
version and builds it) before rebuilding the image. It fails with the list of
available branches if `p2-inc/keycloak` has no matching `<version>_crdb`.

## Distribution

Every push to `main` runs `release.yml`, which builds Keycloak, builds and
pushes `phasetwo-keycloak` and `phasetwo-cluster` for `linux/amd64` and
`linux/arm64` with the tags in [Versioning](#versioning), attaches a CycloneDX
SBOM and SLSA provenance, tags the commit, comments the released tag on the PR
it came from, and scans what it pushed. It can also be run by hand with
`workflow_dispatch`; the daily security scan uses that to rebuild on a patched
base.

Releasing from CI is the normal path. Pushing by hand is still possible:

```bash
scripts/build-keycloak.sh
docker buildx build --platform linux/amd64,linux/arm64 \
    --build-context keycloak=.keycloak-build/out \
    --tag quay.io/phasetwo/phasetwo-keycloak:$VERSION --push .
```

but it skips the SBOM, provenance, rolling tags and cluster image. The Keycloak
artifacts are architecture-independent, so one context serves both platforms.

## Security

This section consolidates the *what*, the *how it's built*, and the
*how it's continuously scanned* — everything security-relevant in one
place.

### Image properties

- **Base: Chainguard Wolfi** (`cgr.dev/chainguard/wolfi-base:latest`).
  Minimal, daily-rebuilt distro with same-day CVE patching, glibc (no
  musl quirks for the JVM), and Sigstore-signed packages. The
  builder stages (Maven, a full JDK) are dropped before the final
  image is assembled.
- **Minimal runtime packages:** a JRE (`openjdk-21-jre`, with
  `openjdk-21-default-jvm` for the `default-jvm` symlink), `bash`
  (required by `kc.sh`), and `ca-certificates-bundle`, on top of
  `wolfi-base` itself (which includes `busybox` and `apk`). The JRE is
  floored at `21.0.13.1`, the first Wolfi build with the
  CVE-2026-114938 ("Java4Shell") fix. `apk`'s cache is wiped after the
  install step; there is no `curl`, `wget` binary or build tooling.
- **Truststore guard.** The build fails if the JVM truststore trusts
  a root that has been distrusted for cause (currently the eMudhra
  roots behind the October 2026 key compromise). Trivy cannot see a
  trusted root, so this is checked at build time instead.
- **SBOM and provenance.** Every published image carries a CycloneDX
  SBOM and SLSA provenance, which cover the `libs/ext/` jars and Wolfi
  packages that `libs/pom.xml` does not list:
  `docker buildx imagetools inspect --format '{{ json .SBOM }}' quay.io/phasetwo/phasetwo-keycloak:latest`.
- **Non-root, least-privilege account.** A dedicated `keycloak`
  account is created with UID/GID 2000 (UIDs are overridable at build
  time via `--build-arg USER=… --build-arg UID=… --build-arg GID=…`).
  UID 2000 avoids the UID-1000 collision with default user accounts
  used by many host systems.
- **Strict file permissions.** After copying `/opt/keycloak` into
  place, a `find … -exec chmod` sweep normalises every directory to
  `755`, every file to `644`, restores `755` on `bin/*.sh`, and clears
  any setuid/setgid bits inherited from upstream layers.
- **JVM hardened via `JAVA_OPTS_APPEND`.** Upstream `kc.sh` (in the
  Keycloak distribution) already bakes in `-XX:+ExitOnOutOfMemoryError`,
  the `MaxRAMPercentage / MinRAMPercentage / InitialRAMPercentage` heap
  triple, the `MetaspaceSize / MaxMetaspaceSize` bounds,
  `-XX:+UseG1GC`, `-Djava.security.egd=file:/dev/urandom`,
  `-Dfile.encoding=UTF-8`, and the Flight Recorder defaults, so we
  only append:
  - `-XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heap.hprof`
    — capture diagnostics on OOM (requires a writable `/tmp`; see the
    Kubernetes pod spec below).
  - `-Djava.awt.headless=true` — avoid AWT init for headless workloads.
  - `-XX:-UseBASE64Intrinsics` — run `java.util.Base64` as plain Java
    instead of the JIT's x86-64 AVX-512 intrinsic, where CVE-2026-114938
    lives. Defense in depth on top of the JRE floor; costs a little CPU
    on Base64-heavy paths (JWT/SAML parsing).
- **HTTPS-first defaults.** `KC_HTTP_ENABLED=false` ships in the
  image; cleartext on the pod is an explicit opt-in for callers that
  need it (local `docker-compose` already does this).
- **Health and metrics enabled by default** (`KC_HEALTH_ENABLED`,
  `KC_METRICS_ENABLED`) so Kubernetes can probe `/health/live` and
  `/health/ready` directly. No Dockerfile `HEALTHCHECK` is declared —
  kubelet ignores it and runs its own probes.

### Build pipeline (security properties)

`docker build .` produces the final image from a three-stage build (see
[Building](#building) for the operational view). The security-relevant
points:

1. **Stage 1 (`libs-builder`)** — runs `mvn clean package` with
   `--strict-checksums`, so a corrupted artifact from Maven Central
   fails the build rather than silently shipping. Uses a BuildKit
   `--mount=type=cache` for `~/.m2` to keep this layer fast without
   embedding the cache in the image.
2. **Stage 2 (`keycloak-builder`)** — runs `kc.sh build` to
   pre-augment Quarkus, so production deployments can launch with
   `start --optimized` (no augmentation at runtime, no JDK tools needed
   at boot).
3. **Stage 3 (final runtime)** — `FROM cgr.dev/chainguard/wolfi-base`.
   Carries **only** `/opt/keycloak` across from stage 2; Maven, the JDK
   compiler, source files and the builder images' packages never make it
   into the published image.

### Kubernetes deployment

The image is built non-root, so the orchestrator should enforce the
same from the outside. Recommended pod spec:

```yaml
securityContext:
  runAsNonRoot: true
  runAsUser: 2000
  runAsGroup: 2000
  fsGroup: 2000
  readOnlyRootFilesystem: true
  allowPrivilegeEscalation: false
  capabilities:
    drop: ["ALL"]
volumes:
  - name: tmp
    emptyDir: {}
volumeMounts:
  - name: tmp
    mountPath: /tmp
```

A writable `/tmp` is required because Quarkus uses it for classgen and
the JVM writes its heap dump there on OOM.

### Vulnerability scanning

CVE management is split across three GitHub Actions workflows. The
unifying idea is that the Wolfi base image is rebuilt daily upstream,
so **triggering a fresh release is itself the patch mechanism** for
OS-package CVEs — no in-place patch layer (Copa, etc.) is needed.

| Workflow | When | What it does | Gate? |
| --- | --- | --- | --- |
| `verify.yml` | every PR | tests `build-keycloak.sh`, checks extension versions are on Central, builds the image, checks it reports the pinned Keycloak version, runs Trivy + OpenVEX, uploads report | non-gating by default (`exit-code: 0`); flip to `'1'` + branch protection for hard gating |
| `release.yml` | every push to `main`, plus `workflow_dispatch` from `security-scan.yml` | builds and pushes multi-arch, then scans the just-pushed `quay.io/...:<VERSION_TAG>` and uploads SARIF (for the GitHub Security tab) + JSON | non-gating record of what shipped |
| `security-scan.yml` | daily 06:17 UTC + `workflow_dispatch` | pulls `quay.io/phasetwo/phasetwo-keycloak:latest`, scans both `linux/amd64` and `linux/arm64` for OS-package CVEs, single-arch for library CVEs, all with OpenVEX applied | dispatches `release.yml` if any OS-package HIGH/CRITICAL CVE remains |

The daily-scan → dispatch loop works because the rebuild's `apk add`
resolves against the now-patched Wolfi repositories, so the freshly
published image goes out clean.

**Library CVEs are reported but do not trigger a rebuild.** A Wolfi
refresh can't fix CVEs in the bundled JARs — the fix path for those is
a `libs/pom.xml` dependency bump, which needs human review. The daily
scan still surfaces them in the job summary and uploaded artifact so
they don't get lost.

### Documenting false positives (OpenVEX)

When Trivy flags a CVE that does not apply to this image — e.g. a
version-string parsing bug in the scanner, or a vulnerability in a code
path that isn't reachable here — add an OpenVEX statement to
`openvex.json` at the repo root. All three workflows pass that file to
Trivy via `vex:` so documented FPs are filtered without blanket
`--ignore-unfixed` style suppressions.

```json
{
  "vulnerability": { "name": "CVE-2025-59250" },
  "products": [
    { "@id": "pkg:maven/com.microsoft.sqlserver/mssql-jdbc@13.2.1" }
  ],
  "status": "not_affected",
  "justification": "vulnerable_code_not_present",
  "impact_statement": "Version 13.2.1.jre11 is in use but Trivy incorrectly parses the version string. This version is patched and safe."
}
```

Allowed `justification` values per the OpenVEX v0.2.0 spec:
`component_not_present`, `vulnerable_code_not_present`,
`vulnerable_code_not_in_execute_path`,
`vulnerable_code_cannot_be_controlled_by_adversary`, or
`inline_mitigations_already_exist`. Always include an
`impact_statement` so auditors have a paper trail — every entry lands
through normal PR review.

## Testing

You can try it in ephemeral, development mode with:

```bash
docker run --name phasetwo_test --rm -p 8080:8080 \
    -e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
    -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin \
    -e KC_HTTP_ENABLED=true \
    -e KC_HTTP_RELATIVE_PATH=/auth \
    quay.io/phasetwo/phasetwo-keycloak:latest \
    start-dev
```

Then open <http://localhost:8080/auth/> and sign in as `admin` / `admin`. On
Keycloak 26 the bootstrap variables are `KC_BOOTSTRAP_ADMIN_USERNAME` and
`KC_BOOTSTRAP_ADMIN_PASSWORD`; the older `KEYCLOAK_ADMIN` ones still work but
log a deprecation warning.

## Releases

- https://quay.io/repository/phasetwo/phasetwo-keycloak?tab=tags
- https://quay.io/repository/phasetwo/phasetwo-cluster?tab=tags

The quay.io repository page is published from
[`quay-description.md`](quay-description.md) by `quay-description.yml`; edit
that file rather than the page.

## Stats collection

This image collects anonymous usage statistics by default via a single HTTP request on startup. This includes version, commit, timestamp, the release tag, and the number of realms, clients, organizations, users and identity providers. In order to block this, set the env var `PHASETWO_ANALYTICS_DISABLED=true`.

---

All documentation, source code and other files in this repository are Copyright 2025 Phase Two, Inc.
