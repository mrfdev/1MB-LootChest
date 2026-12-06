# LootChest compatibility on Paper 26.3 build 263

Build `2.5.9.3-232` uses Paper API `26.3.build.263-stable` and Java 25
bytecode. Build 263 was the newest Paper 26.3 `STABLE` build on November 26.
Paper's download record identifies commit `894b2e1` and the server checksum
listed below. The [Paper documentation index](https://docs.papermc.io/llms.txt),
[downloads documentation](https://docs.papermc.io/misc/downloads-service/),
[roadmap](https://docs.papermc.io/paper/dev/roadmap/) and
[build 263 Javadocs](https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/26.3.build.263-stable/paper-api-26.3.build.263-stable-javadoc.jar)
cover the stable build coordinates, plugin lifecycle, scheduler, cancellable
events and item APIs used here.

## Runtime inputs

| Component | Version | SHA-256 |
| --- | --- | --- |
| [Paper](https://fill.papermc.io/v3/projects/paper/versions/26.3/builds/263) | `26.3-263-STABLE` | `949a1b05063d5bfd9ca324509d1d4726f2051e5bc81bc5f6f5d96f56f3a6e392` |
| [CMI](https://voxel.shop/product/228/cmi/updates) | `9.8.12.0` | `c8cc11ff6be1fda26c77e8454fc3b1a251583ec063621d6f95ac00f48c700bbf` |
| [CMILib](https://www.zrips.net/cmilib/) | `1.6.1.4` | `70dd77411430e3e62b84ea5bff715127d5c4343f35ec7d68c04d2f305a74de8c` |
| [Bolt](https://hangar.papermc.io/pop4959/Bolt/versions/1.2.37) | `1.2.37` | `a290973a093935df31626aff1841507ee488e90be52a51990f1ff3645aa495a6` |
| [Multiverse-Core](https://github.com/Multiverse/Multiverse-Core/releases/tag/5.8.2) | `5.8.2` | `792252b6bbcf17c94ab8385e595281c830d7a40c946aea1832d8a010702bb630` |
| 1MB-Library Core | `1.0.4-834` | `d795403a4d7fb8d94a718edc1f67753cf532f318b4f31d8e31f525e24dfc36f1` |
| 1MB-Library AutoSell | `1.0.4-834` | `3a8b8dd44e1b3b2c1f5d97bbcae472d690a2cc118ae3238a74b782a9507d9b85` |
| CMI Vault | `1.7.3-CMI` | `e31f192d330d86584afd53eedc99765d2232eab8c7a250ecace4cf7185bfc463` |

CMI declares CMILib as a hard dependency. The hologram smoke profile exercises
the listed pair's actual API. AutoSell uses Vault's API to register listeners
in this fixture. LootChest integrates with the AutoSell guard and uses ordinary
Paper command permissions, so LuckPerms and PlaceholderAPI are outside the
direct dependency matrix. The 1MB-Library repository has a historical `v1.0.4`
tag and no GitHub Release. The `1.0.4-834` JARs are the project's established
integration fixture.

## Build and smoke verification

| Process | JDK home | Version and vendor |
| --- | --- | --- |
| Maven, plugin and test compilation | `/Library/Java/JavaVirtualMachines/jdk-25.0.5.1.jdk/Contents/Home` | `25.0.5.1`, Oracle Corporation |
| Surefire, Failsafe, child Java and Paper | `/Library/Java/JavaVirtualMachines/jdk-27.0.1.1.jdk/Contents/Home` | `27.0.1.1`, Oracle Corporation |

The launcher discovers these installed homes dynamically. `./mvnw clean verify`
checks Java 25 class major 69 for plugin and test classes, and the integration
suite checks the distributable's contents. The full build includes 120 unit
and 17 integration tests. The launcher and smoke harness suite adds 31 Python
tests. Use the `1mb-lootchest-v2.5.9.3-build232-paper-26.3` checkout and its
test-server guide to replay this build. The maintained
[local smoke profiles](../test-server.md#current-disposable-smoke) show the
current candidate. Each successful profile writes a `result.json` with the
embedded source commit, artifact and dependency checksums, and both cold-boot
logs in `target/smoke-paper-26.3/`.

The integration profile exercises CMI registry membership, countdown and cleanup,
AutoSell collection on synthetic Java and Bedrock identities, Bolt private-lock
event cancellation, and Multiverse world activation. The standalone and failed
CMI hook profiles check loot, particles, scheduled respawn, reload, and saved
preferences without an active hologram backend.

Manual client gameplay approval remains pending. The published player guide and
command index, and the staff technical import in `mrfdev/1MB-Plugins-Docs`, need
to be synchronized from the updated source when the site is republished.
