# Release Process

`master` receives only manually approved builds. Its latest approved source is
build 230, commit `3dc612feb28e`, tested on Paper 26.3 build 207 and tagged
`1mb-lootchest-v2.5.9.3-build230-approved`. See the
[approval record](releases/compatibility-2026-10-20.md#approval-record) for its
artifact identity. Build 232 is the current candidate, compiled against Paper
26.3 build 241 with additional CMI compatibility coverage on Paper builds 256
and 257.
Manual gameplay approval remains pending. Development and candidate testing
happen on a `codex/<feature>` branch. Source approval and deployment are separate.

## Candidate Checklist

1. Start from the current verified source and create a feature branch. Until
   build 231 is approved into `master`, continue from
   `codex/lootchest-autosell-guard` (the Oracle 25/27 workflow plus AutoSell protection).
2. Increment `revision` for a semantic release and increment `buildNumber`
   exactly once in the root `pom.xml`. This release reserves version `2.5.9.3`
   and build `232` for the CMI compatibility update. Reuse that number after failures.
3. Implement and locally verify the focused change.
4. Commit the candidate source on the feature branch.
5. Build from that clean commit with `./mvnw clean verify` from the repository
   root. The launcher validates installed Oracle JDK 25 for Maven and compilation
   of both plugin and test sources, and Oracle JDK 27 for unit and integration
   test JVMs. It discovers installed homes dynamically without patch pins or
   automatic JDK downloads; see [the build guide](build.md). Keep the Java
   compiler release/source/target at 25 and Paper
   at 26.3 build 241 `STABLE`, API `26.3.build.241-stable`. Preserve historical
   artifacts and reports in `archive/` before cleaning. If unrelated working changes exist, build from a clean worktree of
   the candidate commit. The package phase runs the
   release-jar policy and fails before copying the named artifact if updater,
   metrics, DecentHolograms, proxy, NMS, falling-effect, version-adapter, or
   retired shaded configuration-framework classes are present.
6. Confirm `/lc info` reports the expected semantic version, build, source
   commit, Paper target/build/channel/API, Java target, and artifact filename
   without a `-dirty` suffix.
7. Run `./scripts/smoke-paper-26.3.py target/<candidate>.jar`. It uses the
   maintained local launcher and dynamically resolved Oracle JDK 27, validates the pinned Paper checksum,
   checks the embedded release metadata and dependency versions, exercises
   info/help/list/reload/despawn/respawn/audit, malformed reload recovery,
   new chest creation, custom-item metadata and the async API guard. It checks
   two cold boots, persisted definitions, clean shutdown and port release.
   Run `python3 -m unittest discover -s scripts -p 'test_*.py' -v` for harness
   guards and repeat smoke with `--without-integrations` for the optional-plugin
   fallback. Retain logs under `target/smoke-paper-26.3/`. Never use the
   shared test server for this smoke run. See [local setup](test-server.md).
8. Move the current approved jar into the test server's `archive/` directory and
   install the candidate as the only top-level LootChest jar.
9. Manually test create, edit, open, empty, break, respawn, reload, particles,
   holograms, and every supported container type. Automated coverage separately
   locks Paper 26.3's chest, trapped chest, barrel, 17 shulker boxes, and all
   eight copper oxidation/wax states.
   For AutoSell protection, repeat opening, active-inventory actions, breaking, `/lc give`
   and ground-loot pickup with AutoSell on, off, and still saving its off setting.
   Include full inventories and Java/Bedrock accounts, and confirm blocked
   actions move no loot before a successful manual retry. See the
   [AutoSell verification record](releases/autosell-2026-11-04.md).

Tag an automatically verified upgrade with
`1mb-lootchest-v<version>-build<build>-paper-26.3` and push the feature branch.
The `-approved` tag remains reserved for manual gameplay approval.

Do not move the candidate commit to `master` when any check is incomplete.

## Approval

After manual gameplay approval:

1. Fast-forward `master` to the exact tested candidate commit.
2. Create an annotated tag named
   `1mb-lootchest-v<version>-build<build>-approved` on that commit.
3. Push `master` and the approval tag normally.
4. Keep the approved jar and its checksum with the release record.
5. Retain the immediately previous approved jar in `archive/` as the rollback
   artifact.

The approved JAR, source commit reported by `/lc info`, release source on
`master`, and approval tag must identify the same source. Later documentation-only
commits do not change the approved artifact identity. Deployment must use that
exact approved JAR and checksum. A dirty build can be used for early development
checks, but it is never an approval candidate.

## Rollback

Stop Paper, archive the rejected/current jar, restore the immediately previous
approved jar and matching `plugins/LootChest/` backup, then start Paper and repeat
the smoke checks. Keep exactly one LootChest jar in the top-level `plugins/`
directory.
