# Changelog

## [2026-12-14] - version bump

### Changed
- `aws-cdk` CLI 2.1149.0 -> **2.1150.0** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.278.0 -> **2.279.0**, and the Java smoke `pom.xml` default to match

## [2026-12-08] - npm's bundled glob and minimatch

### Security
- Both images: npm's bundled `glob` 13.0.6 -> **14.0.8** (CVE-2026-118773, CVE-2026-137196,
  CVE-2026-144291) and `minimatch` 10.2.5 -> **11.0.11** (CVE-2026-118764, CVE-2026-140006), all
  MEDIUM. npm pins the older majors, but npm 12 behaves identically on these (install, ci, pack file
  selection, scripts, npx, workspaces, `cdk init` + `synth`). Their new deps sit beside them:
  `@isaacs/nonrecursive-glob-match` 1.1.0 and `path-scurry` 3 (nested under glob). The build asserts
  the floors and that npm still loads.
- Remaining fixable: npm's `tar` 7.5.24 (19 HIGH + CVE-2026-140237 MEDIUM), all needing tar 8,
  which npm 12 can't run (peterk/work#119).

### CI/CD
- `scout-cves` and `scout-cves-java` print every fixable MEDIUM+ finding before the HIGH/CRITICAL
  gate, so mediums show in the job log. The gate is unchanged.

## [2026-12-07] - npm's bundled tar

### Security
- Both images: npm's bundled `tar` 7.5.22 -> **7.5.24** (latest 7.x; CVE-2026-140242, HIGH). The
  build asserts >= 7.5.24.
- Not fixed: 19 more `tar` HIGHs (CVE-2026-140229..140252) are fixed only in tar 8, and tar 8 breaks
  `npm install` on npm 12, which still requires tar ^7. Tracked until npm moves (peterk/work#119).
- Rebuild picks up `openssl` 3.5.10-r0 from v3.24 and, via the existing edge steps, `busybox`
  1.38.0-r9, clearing 6 of the published image's HIGHs (CVE-2026-140044,
  CVE-2026-107493/107494/124709/121482/84786).
- `sqlite-libs` 3.53.4-r0 -> 3.54.1-r0 (an edge build, pulled in by the edge steps) in the Python image; the Java image
  ships no sqlite. CVE-2026-119586 (HIGH) has no published fixed version, so whether 3.54.1 clears it
  is unconfirmed; Trivy does not flag it.

## [2026-11-30] - README badges

### Changed
- `README.md`: Publish Docker badge moved to the current `actions/workflows/` URL; added Docker
  pulls, image version, image size (`latest` and `latest-java`), upstream `aws-cdk`, license, and
  Trivy / Docker Scout badges.

## [2026-11-23] - drop pip from the Python image

### Security
- `Dockerfile`: `py3-pip` is now build-time only, installed and removed in the pip install layer, so
  the image ships no pip (CVE-2026-133949, CRITICAL, failed `scout-cves` on main). The fixed pip
  26.2.1 is edge-only and its vendored SBOM fails Trivy (peterk/work#51). The build asserts pip is gone.

### Removed
- System `pip` in the runtime image. `python3 -m venv` still works and its venv gets the pip 26.2.2
  wheel bundled with python3 (past the CVE fix), so install app deps in a venv.

## [2026-11-23] - version bump

### Changed
- `aws-cdk` CLI 2.1148.1 -> **2.1149.0** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.277.0 -> **2.278.0**, and the Java smoke `pom.xml` default to match

## [2026-11-16] - git from edge

### Security
- Both images: `git` 2.54.1-r0 -> **2.56.1-r0** from Alpine edge (CVE-2026-105437, HIGH, failed
  `scout-cves` on main). v3.24 has no fixed build yet; git is installed from v3.24 first so its
  library deps stay there, then upgraded alone from edge, and the build asserts >= 2.56.1-r0.
  Remove once v3.24 ships it.

## [2026-11-16] - version bump

### Changed
- `aws-cdk` CLI 2.1146.1 -> **2.1148.1** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.274.0 -> **2.277.0**, and the Java smoke `pom.xml` default to match

## [2026-11-10] - ci

### CI/CD
- `docker-scout` pin 1.28.0 -> **1.29.0** in `scout-cves` and `scout-cves-java`.

## [2026-11-10] - musl from edge

### Security
- Both images: `musl` + `musl-utils` 1.2.6-r3 -> **1.2.6-r6** from Alpine edge (CVE-2026-107891, HIGH,
  the last Scout HIGH). v3.24 has no fixed build yet; the build asserts >= r6. Remove once v3.24
  ships it.

## [2026-11-10] - security rebuild

### Security
- Rebuild only, no Dockerfile change. Alpine v3.24 now ships `zlib` 1.4-r0 (CVE-2026-4738,
  CRITICAL, was 1.3.2-r1) and `libexpat` 2.10.0-r0 (CVE-2026-115506, -118370, -117610,
  -113351, HIGH, was 2.9.0-r0); `apk upgrade` picks both up.
- Not fixed: `musl` 1.2.6-r3 CVE-2026-107891 (no newer build in v3.24), `sqlite` CVE-2026-119586
  (no fix). MEDIUM, left for now: npm's bundled `glob` 13.0.6 / `minimatch` 10.2.5 (fixes are
  major bumps) and `pip` 26.1.2 CVE-2026-13346.

## [2026-10-28] - ci

### CI/CD
- `docker-scout` pin 1.24.0 -> **1.28.0** in `scout-cves` and `scout-cves-java`.

## [2026-10-28] - security

### Security
- Java image: maven's bundled `guava` 33.6.0-jre -> **33.7.2-jre** (CVE-2026-102554, HIGH; fixed
  33.7.2). Alpine v3.24 ships maven 3.9.16 with the old jar, so the build swaps it in maven's
  `lib/` for the latest `-jre` release, checks the jar against Maven Central's sha1, and asserts
  maven still starts with only the new jar present.
- python3 CVE-2026-115557 cleared by rebuild: Alpine v3.24 backported 3.14.10-r1 (peterk/work#50).

## [2026-10-26] - version bump

### Changed
- `aws-cdk` CLI 2.1145.0 -> **2.1146.1** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.273.0 -> **2.274.0**, and the Java smoke `pom.xml` default to match

### Fixed
- Bundled-dep patch loops extract with `tar -m`. npm tarballs pin every mtime to 1985, so a
  same-size file (undici 6.29.0 -> 6.29.1 `package.json`) looked unchanged to podman's layer diff
  and local builds silently kept 6.29.0 (CVE-2026-109869) despite the in-step assert passing.

## [2026-10-12] - version bump

### Changed
- `aws-cdk` CLI 2.1144.0 -> **2.1145.0** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.272.0 -> **2.273.0**, and the Java smoke `pom.xml` default to match
  (flagged by the scheduled `check-upgrades` job, peterk/work#44)

### Removed
- Java smoke `pom.xml` jackson 2.22.3 override. `aws-cdk-lib` 2.273.0 depends on `jsii-runtime`
  1.141.0, which pins jackson 2.22.3 itself.

## [2026-10-05] - Maven cache for trivy-deps

### Changed
- New `maven-deps` CI job resolves `smoke/java/pom.xml` into a project-local `.m2/repository`,
  cached on the pom (offline first, dependency plugin pinned). `trivy-deps` pulls that cache and
  points Trivy at it, so a warm cache makes no requests to Maven Central, which had been
  429-blocking the scan (peterk/work#43). A cold cache still falls back to Maven Central.

## [2026-10-05] - version bump

### Changed
- `aws-cdk` CLI 2.1143.0 -> **2.1144.0** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.271.0 -> **2.272.0**, and the Java smoke `pom.xml` default to match
  (flagged by the scheduled `check-upgrades` job, peterk/work#42)

### Security
- Java smoke `pom.xml` pins jackson-core / -databind / -datatype-jsr310 to **2.22.3** over the 2.22.2
  that `jsii-runtime` 1.140.0 brings in (CVE-2026-89407, -89425, -91776, -91777; failed `trivy-deps`).
  Smoke app only, not shipped in either image. Remove once `aws-cdk-lib` moves to `jsii-runtime` >= 1.141.0.

## [2026-09-28] - Trivy scans

### Added
- GitLab CI Trivy jobs from the shared `peterk/ci-templates` include, gating on fixable HIGH/CRITICAL
  alongside Scout: `trivy-deps` (`trivy fs`, every branch), `trivy-image` and `trivy-image-java`
  (the pushed SHA tags, `main` only).

## [2026-09-28] - synth smoke test

### Changed
- CI `smoke-test` / `smoke-test-java` now run `scripts/smoke-synth.sh`: besides the CLI version pin
  (and the `aws-cdk-lib` pin in the Python image), each does a real `cdk synth` of a minimal app under
  `smoke/` (S3 bucket + SQS queue) and asserts both resources are in the template. The Java variant
  builds via Maven against the same `aws-cdk-lib` version the Python image pins.

## [2026-09-28] - version bump

### Changed
- `aws-cdk-lib` (Python) 2.270.0 -> **2.271.0** (flagged by the scheduled `check-upgrades` job)

## [2026-09-25] - version bump

### Changed
- `aws-cdk` CLI 2.1135.1 -> **2.1143.0** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.264.0 -> **2.270.0**

The 2026-08-11 bump below was never merged or published, so this is the first release since
2026-06-24. Rebuild refreshes the `node:22-alpine` base and `apk upgrade` layer.

## [2026-08-11] - version bump

### Changed
- `aws-cdk` CLI 2.1128.0 -> **2.1135.1** (both `Dockerfile` and `Dockerfile.java`)
- `aws-cdk-lib` (Python) 2.260.0 -> **2.264.0**

Rebuild also refreshes the `node:22-alpine` base and the `apk upgrade` layer, picking up
Alpine security patches accumulated since the 2026-06-24 build.

## [2026-06-24] - `pkumaschow/cdk:latest-java`, `gitlab.homelab.com:5050/peterk/cdk:latest-java`

### Added
- **Java image variant** (`Dockerfile.java`), published under `-java` tags
  (`:latest-java`, `:<cdk-version>-java`) on both Docker Hub and the homelab GitLab
  registry. Same `node:22-alpine` base and pinned `aws-cdk@2.1128.0`, but carries
  **OpenJDK 21 + Maven** instead of the Python toolchain so `cdk init app --language java`,
  `mvn package`, and `cdk synth` work out of the box. Mirrors the main image's CVE
  patching (picomatch, brace-expansion, ip-address, undici) and non-root `node` user.
  Verified locally end-to-end (init java → mvn package → synth → CloudFormation template).

### CI/CD
- `.gitlab-ci.yml`: added `build-image-java` (Kaniko, `-java` tags, `image-java.tar` artifact),
  `smoke-test-java` (asserts the pinned aws-cdk version), and `scout-cves-java` (Docker Scout
  CVE gate) — full parity with the main image's build → test → scan stages.
- `.github/workflows/docker-publish.yml`: added a `build-java` job that builds `Dockerfile.java`
  and pushes the `-java` tags to Docker Hub on `main` (compare-on-PR Scout step included).
- `ci.sh`: accepts an optional Dockerfile argument for local Java builds.

## [2026-06-23]

### Security
- Added an accepted-risk exception (OpenVEX, `.vex/cve-2025-60876.openvex.json`) for
  **CVE-2025-60876** — BusyBox `wget` request-line splitting / header injection (MEDIUM, CVSS 6.5).
  Status `not_affected` / `vulnerable_code_not_in_execute_path`: the cdk entrypoint never invokes
  BusyBox `wget`, and the only build-time `wget` use fetches fixed `registry.npmjs.org` URLs. **No
  fixed busybox exists in any Alpine branch yet** — the Dockerfile's `apk upgrade` will clear it
  automatically once Alpine ships a patch. The VEX is consumed by the Scout GitHub action via
  `vex-location`. Remove the statement once a fixed busybox lands.

## [2026-06-22] - `pkumaschow/cdk:latest`, `gitlab.homelab.com:5050/peterk/cdk:latest`

### Security
- Security refresh — the published image was ~2 months stale and Docker Scout flagged fixable
  HIGH/MEDIUM CVEs. Local trivy rescan of a fresh rebuild: **40 → 2** fixable HIGH/MEDIUM.
- Generalised the bundled-dep patch (previously picomatch-only) to also patch **brace-expansion**
  (CVE-2026-33750, CVE-2026-45149) and **ip-address** (CVE-2026-42338) in place across all nested
  `node_modules` — verified cleared.
- OS/apk CVEs (libcrypto3/libssl3, libexpat, musl, nghttp2-libs, libcurl, tar, xz-libs) cleared by
  `apk upgrade`; `urllib3` pinned ≥2.7.0 (CVE-2026-44431, CVE-2026-44432) — verified cleared.
- Added an **undici** patch (toward latest 6.x — CVE-2026-12151 DoS, CVE-2026-9679 header
  injection). undici is bundled inside **npm itself**; the patch computes and asserts 6.27.0 during
  the build but does **not** persist under local rootless podman (an overlayfs/bundled-dependency
  quirk). Retained so the CI Kaniko build + Scout can determine whether it clears there. Low
  runtime risk: npm's HTTP client is not exercised by the `cdk` entrypoint. Tracking an upstream
  npm bump as the durable fix.

### Changed
- AWS CDK CLI: 2.1124.1 → **2.1128.0**
- aws-cdk-lib: 2.257.0 → **2.260.0**

## [2026-05-25] - `pkumaschow/cdk:latest`, `gitlab.homelab.com:5050/peterk/cdk:latest`

### Changed
- AWS CDK CLI: 2.1115.1 → **2.1124.1**
- aws-cdk-lib: 2.246.0 → **2.257.0**
- README refreshed — removed stale Python 3.7.9 claim and orphaned "needs more work" note; added GitLab homelab registry pull instructions and a TypeScript example alongside Python.
- `ci.sh` repurposed as a local-build convenience (no more GoCD `/godata/pipelines` path).

### CI/CD
- Added `.gitlab-ci.yml` with a Kaniko-based build that pushes to the homelab GitLab container registry at `gitlab.homelab.com:5050/peterk/cdk` with three tags per build: `:latest`, `:<cdk-version>`, `:<short-sha>`.
- Added a Docker Scout CVE scan stage to the GitLab pipeline (gates the build on fixable HIGH/CRITICAL findings via `--only-fixed --exit-code`).
- Pinned all GitHub Actions in `docker-publish.yml` to commit SHAs (`actions/checkout`, `docker/setup-buildx-action`, `docker/login-action`, `docker/build-push-action`, `docker/scout-action`) to harden the supply chain.
- Added `.dockerignore` — keeps `.git`, CI metadata, README/CHANGELOG/LICENSE and local dotfiles out of the build context.

## [2026-04-08] - `pkumaschow/cdk:latest`

### Changed
- AWS CDK CLI: unpinned → 2.1115.1
- aws-cdk-lib: unpinned → 2.246.0

## [2026-04-01] - `pkumaschow/cdk:latest`

### Changed
- Base image updated from `alpine:3.12` + manual Node/Python builds to `node:22-alpine`
  - Node.js: 14.13.1 → 22 LTS
  - Python: 3.7.9 (built from source) → 3.12 (via Alpine apk)
  - Removed ~220 lines of from-source build complexity
- Alpine base unpinned from `node:22-alpine3.21` to `node:22-alpine` to track latest security patches
- `apk upgrade --no-cache` added to apply all OS-level security patches at build time
- AWS CDK: v1 (individual pip packages) → v2 (`aws-cdk-lib` + `constructs`)
- npm updated to latest at build time to resolve bundled dependency CVEs
- Added non-root user (`node`, uid 1000) as default runtime user
- Removed Yarn installation (not required for CDK usage)

### Security
- **CVE-2025-15467** (CRITICAL) — OpenSSL: Remote code execution via oversized Initialization Vector; fixed by `apk upgrade` → `libcrypto3`/`libssl3` 3.5.5-r0
- **CVE-2025-69419** (HIGH) — OpenSSL: Arbitrary code execution via out-of-bounds write in PKCS#12 processing; fixed by `apk upgrade`
- **CVE-2025-69421** (HIGH) — OpenSSL: Denial of Service via malformed PKCS#12 file; fixed by `apk upgrade`
- **CVE-2026-23745** (HIGH) — node-tar: Arbitrary file overwrite via symlink poisoning; fixed by `npm@latest` (bundles tar ≥ 7.5.3)
- **CVE-2026-23950** (HIGH) — node-tar: Arbitrary file overwrite via Unicode path collision race condition; fixed by `npm@latest` (bundles tar ≥ 7.5.4)
- **CVE-2026-24842** (HIGH) — node-tar: Arbitrary file creation via hardlink path traversal bypass; fixed by `npm@latest` (bundles tar ≥ 7.5.7)
- **CVE-2026-26960** (HIGH) — node-tar: Arbitrary file read/write via malicious archive hardlink creation; fixed by `npm@latest` (bundles tar ≥ 7.5.8)
- **CVE-2026-29786** (HIGH) — node-tar: Hardlink path traversal via drive-relative linkpath; fixed by `npm@latest` (bundles tar ≥ 7.5.10)
- **CVE-2026-31802** (HIGH) — node-tar: File overwrite via drive-relative symlink traversal; fixed by `npm@latest` (bundles tar ≥ 7.5.11)
- **CVE-2026-33671** (HIGH) — picomatch: ReDoS via extglob patterns (`+(a|aa)`, `+(*|?)` etc.); fixed by patching all nested picomatch instances (including aws-cdk bundled copies) to latest via tarball replacement
- **CVE-2026-24049** (HIGH) — wheel/setuptools: Path traversal in `wheel.cli.unpack` — chmod applies unsanitized archive filename allowing permission modification outside extraction directory; fixed by `pip3 install --upgrade wheel setuptools`

### CI/CD
- Replaced `elgohr/Publish-Docker-Github-Action` with `docker/build-push-action@v6`
- Added Docker layer caching via GitHub Actions cache
- Added SLSA provenance attestation (`provenance: mode=max`) on main branch builds
- Added SBOM attestation (`sbom: true`) on main branch builds
- Integrated Docker Scout: vulnerability comparison on PRs, CVE recording on main
- Publish now triggers only on pushes to `main` (previously all branches)
