# LootChest build 233 unloaded-world warnings

Build `2.5.9.3-233` adds [`Quiet_Unloaded_Worlds`](../configuration.md#reload-and-restart-behavior)
and [`/lc reload --warn-unloaded`](../commands.md). The list defaults to empty.
It uses exact saved world names and controls the individual warning lines.
Deferred definitions remain saved and visible in the load summary and audit.

## Artifact and toolchain

| Item | Value |
| --- | --- |
| Artifact | `1MB-LootChest-v2.5.9.3-233-CMI-j25-26.3.jar` |
| Embedded source | `6db48172bef4`, clean checkout |
| SHA-256 | `a004918f8332ea3dd8185ef38722cccfa7b1910750fc8953790ae92c8ee5da11` |
| Paper target | `26.3-263-STABLE`, API `26.3.build.263-stable` |
| Maven and compilation | Oracle Corporation `25.0.5.1`, `/Library/Java/JavaVirtualMachines/jdk-25.0.5.1.jdk/Contents/Home` |
| Test forks and Paper | Oracle Corporation `27.0.1.1`, `/Library/Java/JavaVirtualMachines/jdk-27.0.1.1.jdk/Contents/Home` |
| Bytecode | Java 25, major 69 for 86 plugin and 30 test classes |

`./mvnw clean verify` passed 120 unit tests and 17 integration tests. The Python
launcher and smoke-harness suite passed 31 tests. The Paper API is documented
in the [build 263 Javadocs](https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/26.3.build.263-stable/paper-api-26.3.build.263-stable-javadoc.jar).

## Disposable Paper checks

The focused smoke checks use four synthetic definitions named `Halloween01`
through `Halloween04`. With their world on the quiet list, startup and plain
reload logged no per-chest warnings and still reported four deferred definitions.
The one-time override logged exactly four warnings. The following plain reload
was quiet.
An empty list enabled the warnings on reload, and an unlisted test world
still produced its warning with the quiet list enabled. The harness compared the
exact saved YAML before and after the warning checks.

The integrated run used CMI `9.8.12.0`, CMILib `1.6.1.4`, Multiverse-Core `5.8.2`,
Bolt `1.2.37`, CMI Vault `1.7.3-CMI` and 1MB-Library Core/AutoSell `1.0.4-834`.
After Multiverse loaded the fixture world, `/lc reload` activated all 30 saved
chests. The targeted audit found each Halloween chest present as a physical
chest and reported no lifecycle inconsistencies.

Both cold boots passed. The second boot left the seasonal world unloaded and
omitted the quiet setting. The default produced all four warnings at startup
and on ordinary reload. The saved definitions survived both boots.

Each profile saved `result.json`, both boot logs and the saved YAML snapshots
under `target/smoke-paper-26.3/`.

| Profile | Result | Run directory |
| --- | --- | --- |
| Integrated | Two clean boots, warning controls and four reactivated chests | `cmi-integrated-20261206-081606-692742` |
| Standalone | Two clean boots, warning controls and chest lifecycle without optional integrations | `standalone-20261206-081800-737379` |
| Failed CMI hook | Two clean boots and chest lifecycle with CMI hologram fallback | `cmi-failed-hook-20261206-081930-870729` |

Manual client gameplay approval is pending. The live server was untouched.
