# LootChest Paper Modernization

This roadmap began with the Paper 26.2 / Java 25 CMI baseline. `master` preserves
the gameplay-approved build 230 on Paper 26.3 build 207. The current candidate
is build 233. It adds unloaded-world warning controls and carries forward the
Oracle 25/27 workflow, AutoSell collection protection and runtime CMI hologram
API checks. Manual gameplay approval remains pending.

- [x] **Release baseline discipline**
  - [x] Preserve build 196 with the `1mb-lootchest-v2.5.9.1-build196-2026-snapshot` tag.
  - [x] Preserve manually approved build 198 with the `1mb-lootchest-v2.5.9.1-build198-approved` tag.
  - [x] Preserve manually approved build 199 with the `1mb-lootchest-v2.5.9.1-build199-approved` tag.
  - [x] Preserve manually approved build 200 with the `1mb-lootchest-v2.5.9.1-build200-approved` tag.
  - [x] Preserve build 203 as the final direct WorldGuard integration rollback with the `1mb-lootchest-v2.5.9.1-build203-last-worldguard-support` tag.
  - [x] Preserve manually approved build 212 with the `1mb-lootchest-v2.5.9.1-build212-approved` tag.
  - [x] Preserve manually approved build 220 with the `1mb-lootchest-v2.5.9.1-build220-approved` tag and retain build 212 for rollback.
  - [x] Preserve manually approved build 221 with the `1mb-lootchest-v2.5.9.1-build221-approved` tag and retain build 220 for rollback.
  - [x] Preserve manually approved build 222 with the `1mb-lootchest-v2.5.9.1-build222-approved` tag and retain build 221 for rollback.
  - [x] Preserve manually approved build 224 with the `1mb-lootchest-v2.5.9.1-build224-approved` tag and retain builds 223 and 222 for rollback.
  - [x] Preserve manually approved build 225 with the `1mb-lootchest-v2.5.9.1-build225-approved` tag and retain build 224 for rollback.
  - [x] Preserve manually approved build 230 at `3dc612feb28e` with `1mb-lootchest-v2.5.9.3-build230-approved` and retain build 225 for rollback.
  - [x] Promote candidate builds to `master` only after Paper smoke tests and manual gameplay approval.
  - [x] Show the artifact build number, source commit, Paper target, and Java target at startup and in `/lc info`.
  - [x] Tag every live-approved artifact and retain the immediately previous rollback jar.

- [x] **1. Low-risk modernization**
  - [x] Compile against the latest Paper 26.2 API while retaining Java 25 bytecode.
  - [x] Let Paper provide the matching Adventure API instead of pinning a conflicting version.
  - [x] Standardize Maven and resource encoding on UTF-8.
  - [x] Remove dead metrics code and dependencies that have no runtime use.
  - [x] Remove the upstream update checker and its outbound request code.
  - [x] Replace straightforward deprecated Paper/Bukkit calls with their current equivalents.
  - [x] Remove obsolete Minecraft 1.x runtime branches while preserving config, chest data, commands, and behavior.
  - [x] Build and smoke-test the result on Paper 26.2.
- [x] **2. Scheduler and spawn-work cleanup**
  - [x] Replace deprecated async-to-sync scheduler chains with explicit Paper scheduler APIs.
  - [x] Keep Bukkit world/entity/inventory access on the server thread.
  - [x] Batch or stagger large chest reload/respawn work to avoid main-thread spikes.
  - [x] Track all plugin tasks in one registry and cancel them on reload and shutdown.
  - [x] Complete manual empty, break, hologram, reload, and respawn gameplay validation for build 199.
- [x] **3. Listener and lifecycle hardening**
  - [x] Correct inventory raw-slot, drag, close, and quit handling.
  - [x] Track chest access from `InventoryOpenEvent` rather than fragile interaction assumptions.
  - [x] Audit explosion, hopper, piston, and protection handling for every supported container.
  - [x] Keep the proven event-driven lifecycle; the broad idempotent rewrite is intentionally not planned after rejected builds 213-216 regressed empty-container cleanup.
  - [x] Index Lootboxes by world UUID and block coordinates instead of scanning every saved chest.
    - [x] Add a non-authoritative shadow index and debug-only scan comparison in build 221.
    - [x] Add a guarded index-first lookup with exact-location validation, scan fallback, and self-repair in build 222.
    - [x] Promote the guarded index to the primary lookup after shadow and manual gameplay validation.
  - [x] Add a read-only lifecycle audit for containers, duplicate locations, index entries, holograms, particles, and respawn tasks in build 223.
  - [x] Treat natural copper chest oxidation/wax states as one valid physical container in lifecycle audits and improve audit readability in build 224.
  - [x] Add targeted `/lc audit <chest>` details and clickable teleport actions in build 225.
- [ ] **4. Remove unsupported platforms and integrations**
  - [x] Remove Bungee messaging, plugin channels, `SpigotConfig`, copied byte-stream helpers, and proxy config defaults.
  - [x] Remove Spigot, Bungee, Velocity, Folia, and Minecraft 1.x support claims from maintained documentation.
  - [x] Remove the unused direct WorldGuard random-spawn integration, compile dependency, and obsolete soft dependency.
  - [x] Inventory the actual 1MoreBlock protection plugins; retain Bolt, leave PlotSquared inactive, and remove unused Towny, Factions, MassiveCore, FactionsX, Residence, GriefPrevention, and Lootin compatibility code and dependencies.
  - [ ] Manually verify that an unauthorized player cannot open or break a Bolt-locked Lootbox after a Bolt or Paper update.
  - [x] Keep CMI/CMILib integration runtime-optional and document the supported versions.
- [x] **5. Remove version-specific NMS falling packages**
  - [x] Remove the unused falling-package feature rather than replacing it with another animation.
  - [x] Force legacy config and saved chest flags to `false` without breaking existing YAML data.
  - [x] Remove the command, editor toggle, runtime animation code, reflection, NMS packets, Spigot snapshot, and SpecialSource.
  - [x] Delete all inactive legacy adapter source modules after the active build no longer references them.
  - [x] Smoke-test copied live data on Paper 26.2, including reload, respawn, migration, and clean shutdown.
  - [x] Complete manual empty/break/respawn gameplay validation before promoting the candidate.
- [x] **6. Replace the shaded configuration framework**
  - [x] Replace `SimpleJavaPlugin` with a small local configuration/language manager on plain `JavaPlugin`.
  - [x] Preserve existing YAML files, defaults, comments where possible, and migration behavior.
  - [x] Remove the shaded framework dependency after reload and failure-path testing.
- [x] **7. Automated compatibility coverage**
  - [x] Add tests for config and saved chest-data migration.
  - [x] Add tests for particle fallback and supported container classification.
  - [x] Add regression coverage for emptying, breaking, despawning, reloading, and hologram cleanup.
  - [x] Add a repeatable Paper 26.2 smoke test for enable, commands, reload, respawn, and clean shutdown.
  - [x] Assert release jars contain no updater, metrics, DecentHolograms, proxy, NMS, or legacy adapter classes.
  - [x] Validate chest, trapped chest, barrel, shulker, and every copper chest state.
- [x] **8. Saved-data definition hardening**
  - [x] Validate each deserializable saved Lootbox independently without escalating a per-child schema failure into whole-file recovery.
  - [x] Preserve rejected definitions while loading valid siblings and skipping automatic migrations for rejected data.
  - [x] Reserve rejected names against command and developer-API overwrite paths.
  - [x] Report rejected, world-deferred, and activation-failed definitions through startup logs and `/lc audit`.
  - [x] Remove previously active physical containers before validated definitions are reloaded, and restore full block-state snapshots when a pre-commit abort occurs.
  - [x] Document validation, repair, reload, and backup-recovery behavior.

- [ ] **9. Oracle toolchains, AutoSell collection protection, and CMI compatibility**
  - [x] Validate installed Oracle JDK 25 for Maven and both source compilations, and Oracle JDK 27 for tests and local Paper runs; retain Java 25 bytecode.
  - [x] Pin build 231 to Paper 26.3 build 241 STABLE and its exact API/checksum.
  - [x] Check AutoSell before opening, inventory actions, breaking, direct grants and marked ground-loot pickup; preserve item metadata.
  - [x] Verify build 231 from clean source with unit and integration tests, Python checks, and integrated and standalone Paper smoke profiles. See the [AutoSell verification record](docs/releases/autosell-2026-11-04.md).
  - [x] In build 232, enable CMI holograms when the API is available and preserve the configured preference if the hook fails.
  - [x] In build 233, allow staff to quiet warnings for known unloaded worlds and show them on demand during a reload.
  - [ ] Complete real Java and Bedrock client gameplay approval on the full plugin stack for the exact build 233 candidate, including the [AutoSell collection checks](docs/release-process.md#candidate-checklist).
