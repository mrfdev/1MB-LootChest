# CMI hologram compatibility on Paper 26.3 build 257

LootChest build `2.5.9.3-232` opens the optional hologram hook when CMI and
CMILib are enabled and the hologram API is available. `/lc info` reports the hook
status and detected dependency versions. When the hook is unavailable, LootChest
logs the reason once and keeps the configured `UseHologram` preference for
another attempt on reload or restart.

## Verified JARs

| JAR | Version | SHA-256 |
| --- | --- | --- |
| `1MB-LootChest-v2.5.9.3-232-CMI-j25-26.3.jar` | `2.5.9.3-232` | `99a0064cd0206bd694de9121b310a237004e0f2c072269b9a92ec6b323035234` |
| `paper-26.3-257.jar` | Paper 26.3 build 257, `STABLE`, commit `d81ca50` | `64a5bd44910cb982b2648e9a35036cc95a6de4d561e15812aecf5411f84f7b01` |
| `CMI-9.8.12.0.jar` | `9.8.12.0` | `c8cc11ff6be1fda26c77e8454fc3b1a251583ec063621d6f95ac00f48c700bbf` |
| `CMILib1.6.1.3.jar` | `1.6.1.3` | `856962ace9555b3425d91070cfc41dd1b64c416b21687466c24ecbef85a1d7ed` |
| `CMI-9.8.11.3.jar` | `9.8.11.3`, unlisted compatibility control | `59d9633a41b79b29433c67fdcecda1a871b08a52cea675da24f165f44a0ff06f` |

The Paper and dependency JARs came from the local CMIBot project and its archive.
The Paper checksum matched its official download record. The build 257 Javadocs
confirmed the plugin enable state, metadata, and scheduler APIs used in the
verification. [Paper build 257 download record](https://fill.papermc.io/v3/projects/paper/versions/26.3/builds/257)
· [Paper build 257 Javadoc artifact](https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/26.3.build.257-stable/paper-api-26.3.build.257-stable-javadoc.jar)

The LootChest JAR embeds working-tree provenance `cb9190a38ca5-dirty`. Its
maintained compile target is Paper API `26.3.build.241-stable`. This record
covers automated local verification. Manual gameplay approval is pending.

## Clean Maven verification

| Process | Installed JDK home | Actual version and vendor |
| --- | --- | --- |
| Maven 3.10.1, plugin and test compilation | `/Library/Java/JavaVirtualMachines/jdk-25.0.5.1.jdk/Contents/Home` | `25.0.5.1`, Oracle Corporation |
| Surefire, Failsafe, child Java and Paper | `/Library/Java/JavaVirtualMachines/jdk-27.0.1.1.jdk/Contents/Home` | `27.0.1.1`, Oracle Corporation |

`./mvnw clean verify` passed 120 unit tests and 17 integration tests, with zero
failures, errors, or skips. Oracle 25 compiled 86 production and 30 test class
files with `--release 25`. All class files have major version 69. JUnit fork and
child-Java checks verified Oracle 27. All 30 Python launcher and harness tests
passed. Maven and Python logs are in `.scratch/cmi-paper257-verification/`.

## Local Paper smoke tests

All four profiles passed two cold boots using the same LootChest JAR on disposable
`127.0.0.1` instances. Each boot activated 26 saved definitions, deferred four
for an unloaded world, exercised the console commands, and shut down cleanly.
Saved definitions survived the restart and all fixture ports were released.

| Profile | CMI and CMILib | Result | Smoke evidence directory |
| --- | --- | --- | --- |
| `--cmi-holograms` | `9.8.12.0` and `1.6.1.3` | Enabled, zero version-pair warnings | `cmi-holograms-20261122-102927-956868` |
| `--cmi-holograms`, unlisted control | `9.8.11.3` and `1.6.1.3` | Enabled, zero version-pair warnings | `cmi-holograms-20261122-103048-338054` |
| `--without-integrations` | Both absent | Fallback with one missing-dependency warning per boot | `standalone-20261122-103207-706251` |
| `--cmi-holograms --fail-cmi-hook` | Synthetic CMI `0.0.0` and CMILib `1.6.1.3` | Fallback with one linkage warning per boot | `cmi-failed-hook-20261122-103317-854706` |

Both working pairs had 26 transient registry entries and in-place countdown
updates after startup, reload, and respawn. The registry was empty after despawn
and immediately before CMI disabled. Both fallback profiles kept
`UseHologram: true` in memory and on disk, then exercised loot, scheduled
respawn, particle registration, bulk commands, reload, and persistence with the
hologram hook unavailable. The synthetic fixture omitted CMI's API classes to
trigger `NoClassDefFoundError` and had SHA-256
`2d52b6f0e95ae9423059e156aeca84ed5260fa8e78bc610c0d47a2476971d587`.

The working-tree JAR, Maven reports, and smoke evidence are preserved under
`archive/cmi-paper257-working-tree-20261122/`. The directories above are under
the archived `target/smoke-paper-26.3/` and contain `result.json`, both boot logs,
and the saved data after each boot. The harness invocation and fixture setup are
documented in the [local test guide](../test-server.md#current-disposable-smoke).

## Clean-source rerun

The later clean build at `98b4326c6bfc` produced SHA-256
`84d65db4469c52a888b183f6706b714c61dc94b346fc275cf869198865b6d624`.
It passed 120 unit, 17 integration and 30 Python tests. All four Paper 257
profiles above passed again, each over two cold boots. The clean artifact,
reports and smoke logs are local under `archive/compatibility-20261126-preflight/`.
