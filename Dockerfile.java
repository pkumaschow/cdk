FROM node:22-alpine

# Cache-bust the apk-upgrade layer so each CI build pulls the latest
# Alpine security patches (CI passes APK_REFRESH=${{ github.run_id }}).
ARG APK_REFRESH=daily

# Upgrade all OS packages to pick up latest security patches (fixes OpenSSL CVEs)
RUN apk upgrade --no-cache

# musl CVE-2026-107891 (HIGH) is fixed in 1.2.6-r6, which only edge has; v3.24 is stuck on r3.
# Take musl + musl-utils (no deps) from edge alone, and assert the version so it can't no-op.
# Drop this once v3.24 ships >= 1.2.6-r6.
RUN apk upgrade --no-cache --repository=https://dl-cdn.alpinelinux.org/alpine/edge/main musl musl-utils && \
    test "$(apk version -t "$(apk info -e -v musl | sed 's/^musl-//')" 1.2.6-r6)" != "<"

# Install the Java toolchain and git.
#   openjdk21 — JDK for compiling/running Java CDK apps
#   maven     — Java build tool invoked by `cdk synth`/`cdk deploy`
#   git       — required by `cdk init`
#
# Alpine's maven bundles guava in its lib/ dir; swap it for the latest -jre release
# (CVE-2026-102554, fixed 33.7.2). The jar is checked against Maven Central's sha1, and
# maven must still start on the new jar with no other guava left beside it.
RUN apk add --no-cache openjdk21 maven git && \
    MVN_LIB=/usr/share/java/maven-3/lib && \
    M2=https://repo1.maven.org/maven2/com/google/guava/guava && \
    GUAVA_VERSION=$(wget -qO- "$M2/maven-metadata.xml" | grep -o '<version>[^<]*-jre</version>' | sed 's/<[^>]*>//g' | sort -V | tail -1) && \
    echo "Patching maven's bundled guava -> ${GUAVA_VERSION}" && \
    wget -qO /tmp/guava.jar "$M2/${GUAVA_VERSION}/guava-${GUAVA_VERSION}.jar" && \
    echo "$(wget -qO- "$M2/${GUAVA_VERSION}/guava-${GUAVA_VERSION}.jar.sha1")  /tmp/guava.jar" | sha1sum -c - && \
    rm -f "$MVN_LIB"/guava-*.jar && \
    mv /tmp/guava.jar "$MVN_LIB/guava-${GUAVA_VERSION}.jar" && \
    test "$(ls "$MVN_LIB"/guava-*.jar)" = "$MVN_LIB/guava-${GUAVA_VERSION}.jar" && \
    mvn -v >/dev/null

# git CVE-2026-105437 (HIGH) is fixed in 2.56.1-r0, which only edge has; v3.24 is stuck on 2.54.1-r0.
# Install from v3.24 first so git's library deps stay on v3.24, then take git alone from edge
# (same sonames) and assert the version so it can't no-op.
# Drop this once v3.24 ships >= 2.56.1-r0.
RUN apk upgrade --no-cache --repository=https://dl-cdn.alpinelinux.org/alpine/edge/main git && \
    test "$(apk version -t "$(apk info -e -v git | sed 's/^git-//')" 2.56.1-r0)" != "<"

# Update npm to latest by extracting tarball directly — npm publishes with all bundled deps included,
# so no npm install step is needed. This avoids the npm@10→npm@11 self-upgrade circular failure on Alpine.
# Extract to temp dir first, then clean-swap to avoid stale npm@10 files breaking npm@11.
RUN NPM_VERSION=$(npm view npm version) && \
    mkdir -p /tmp/npm-latest && \
    wget -qO- "https://registry.npmjs.org/npm/-/npm-${NPM_VERSION}.tgz" | \
    tar xz -C /tmp/npm-latest --strip-components=1 && \
    rm -rf /usr/local/lib/node_modules/npm && \
    mv /tmp/npm-latest /usr/local/lib/node_modules/npm

# Install AWS CDK v2 CLI
RUN npm install -g aws-cdk@2.1149.0

# Patch nested vulnerable deps that aws-cdk vendors inside its own node_modules — npm upgrades
# alone do not cover these bundled copies. Each is replaced in-place with the latest published
# version across every nested directory:
#   picomatch        CVE-2026-33671 (ReDoS via extglob patterns)
#   brace-expansion  CVE-2026-33750, CVE-2026-45149 (ReDoS)
#   ip-address       CVE-2026-42338
RUN for pkg in picomatch brace-expansion ip-address; do \
      PKG_VERSION=$(npm view "$pkg" version) && \
      find /usr/local/lib/node_modules -type d -name "$pkg" 2>/dev/null | \
      while read dir; do \
        wget -qO- "https://registry.npmjs.org/${pkg}/-/${pkg}-${PKG_VERSION}.tgz" | \
        tar xzm --strip-components=1 -C "$dir"; \
      done; \
    done

# Patch undici (bundled inside npm) within its v6 line. A major bump (v7/v8) could break npm's
# HTTP, so stay on the latest 6.x — fixes CVE-2026-12151 (DoS) and CVE-2026-9679 (header injection).
# Overwrite in place (NO rm of the dir — removing a lower-layer dir and recreating it does not
# survive image flattening on overlayfs). `tar -m` stamps extracted files with the current time:
# npm tarballs fix every mtime to 1985, so a same-size file (6.29.0 -> 6.29.1 package.json) looks
# unchanged to podman's layer diff and the patch is silently dropped. Version via node (npm's --json array is ascending) to
# avoid shell-sort quirks; the result is asserted so the build can't silently no-op.
RUN UNDICI_VERSION=$(npm view 'undici@^6' version --json | node -e 'const d=JSON.parse(require("fs").readFileSync(0,"utf8"));console.log(Array.isArray(d)?d[d.length-1]:d)') && \
    echo "Patching bundled undici -> ${UNDICI_VERSION}" && \
    find /usr/local/lib/node_modules -type d -name undici 2>/dev/null | \
    while read dir; do \
      wget -qO- "https://registry.npmjs.org/undici/-/undici-${UNDICI_VERSION}.tgz" | \
      tar xzm --overwrite --strip-components=1 -C "$dir"; \
    done && \
    test "$(node -p "require('/usr/local/lib/node_modules/npm/node_modules/undici/package.json').version")" = "${UNDICI_VERSION}"

# Patch tar (bundled inside npm) to the latest 7.x: >= 7.5.24 fixes CVE-2026-140242. The other 19
# tar HIGHs Scout reports (CVE-2026-140229..140252) are fixed only in tar 8, and tar 8 breaks
# `npm install` on npm 12 (tested 2026-12-07); npm still requires tar ^7. Same in-place, `tar -m`
# overwrite as undici above; the floor is asserted so the build can't silently no-op.
# Drop this once npm ships a tar 8 line (peterk/work#119).
RUN TAR_VERSION=$(npm view 'tar@^7' version --json | node -e 'const d=JSON.parse(require("fs").readFileSync(0,"utf8"));console.log(Array.isArray(d)?d[d.length-1]:d)') && \
    echo "Patching bundled tar -> ${TAR_VERSION}" && \
    d=/usr/local/lib/node_modules/npm/node_modules/tar && \
    wget -qO- "https://registry.npmjs.org/tar/-/tar-${TAR_VERSION}.tgz" | \
    tar xzm --overwrite --strip-components=1 -C "$d" && \
    node -e 'const v=require(process.argv[1]+"/package.json").version.split(".").map(Number);if(v[0]!==7||v[1]<5||(v[1]===5&&v[2]<24))process.exit(1)' "$d"

# Patch glob + minimatch (bundled inside npm) across a major: glob >= 14.0.6 fixes CVE-2026-118773,
# CVE-2026-137196, CVE-2026-144291; minimatch >= 11.0.8 fixes CVE-2026-118764, CVE-2026-140006 (all
# MEDIUM). npm pins glob ^13 / minimatch ^10, but npm 12 runs identically on the new majors (tested
# 2026-12-08: install, ci, pack file selection, scripts, npx, workspaces, cdk init + synth).
# New deps go beside them: @isaacs/nonrecursive-glob-match at npm's top level (a new name), and
# path-scurry ^3 nested under glob, since npm's own modules stay on path-scurry 2. Every version is
# resolved before the swap, because npm view itself loads glob. The floors are asserted, and
# `npm ls -g` loads arborist (which requires minimatch), so a broken swap fails the build.
RUN latest() { npm view "$1" version --json | node -e 'const d=JSON.parse(require("fs").readFileSync(0,"utf8"));console.log(Array.isArray(d)?d[d.length-1]:d)'; } && \
    get() { [ -n "$2" ] && mkdir -p "$3" && wget -qO- "https://registry.npmjs.org/$1/-/${1##*/}-$2.tgz" | tar xzm --overwrite --strip-components=1 -C "$3"; } && \
    N=/usr/local/lib/node_modules/npm/node_modules && \
    GLOB=$(latest 'glob@^14') && MM=$(latest 'minimatch@^11') && \
    NGM=$(latest '@isaacs/nonrecursive-glob-match@^1') && PS=$(latest 'path-scurry@^3') && \
    echo "Patching bundled glob -> $GLOB, minimatch -> $MM (+ nonrecursive-glob-match $NGM, path-scurry $PS)" && \
    get glob "$GLOB" "$N/glob" && \
    get minimatch "$MM" "$N/minimatch" && \
    get @isaacs/nonrecursive-glob-match "$NGM" "$N/@isaacs/nonrecursive-glob-match" && \
    get path-scurry "$PS" "$N/glob/node_modules/path-scurry" && \
    node -e 'const v=(p)=>require(process.argv[1]+"/"+p+"/package.json").version.split(".").map(Number), ge=(a,b)=>a[0]===b[0]&&(a[1]>b[1]||(a[1]===b[1]&&a[2]>=b[2])); if(!ge(v("glob"),[14,0,6])||!ge(v("minimatch"),[11,0,8]))process.exit(1); require(process.argv[1]+"/glob"); require(process.argv[1]+"/minimatch")' "$N" && \
    npm ls -g --depth=0 >/dev/null

RUN rm -rf /var/cache/apk/*

ENV JAVA_HOME=/usr/lib/jvm/java-21-openjdk
ENV PATH=$JAVA_HOME/bin:$PATH

WORKDIR /src
RUN chown node:node /src

# OCI image labels — placed late so version-only changes don't invalidate
# the heavy RUN layers above. CDK_VERSION is passed in from CI.
ARG CDK_VERSION="unknown"
LABEL org.opencontainers.image.title="cdk-java" \
      org.opencontainers.image.description="AWS CDK CLI on node:22-alpine with Java (JDK 21 + Maven) toolchain" \
      org.opencontainers.image.source="https://github.com/pkumaschow/cdk" \
      org.opencontainers.image.licenses="MIT" \
      org.opencontainers.image.version="${CDK_VERSION}"

USER node

ENTRYPOINT ["/usr/local/bin/cdk"]

CMD ["--help"]
