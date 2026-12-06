# Troubleshooting

## Lootbox Does Not Enable

Confirm the maintained Paper 26.3 build 263 (`STABLE`) target and the actual
server Java version first. Paper requires Java 25 or newer; the project tests
on installed Oracle JDK 27 and compiles with dynamically selected Oracle JDK 25
to Java 25 bytecode. `UnsupportedClassVersionError` means the runtime is too old
for the class named in the error. See [the build guide](build.md) for JDK
selection. Remove duplicate LootChest/Lootbox jars and inspect the first
LootChest exception in `logs/latest.log` rather than later shutdown noise.

## AutoSell Blocks Loot Collection

With `1MB-CMIAPI-AutoSell` enabled, its safety check runs before opening,
inventory interactions, breaking, direct grants, and marked ground-loot pickup.
The player's message determines the next step:

| Message | Action |
| --- | --- |
| AutoSell is on | Run `/autosell toggle` once to turn it off, then retry collection. |
| AutoSell is finishing a transaction or saving its off setting | Wait briefly and retry; repeatedly toggling can turn AutoSell back on. |
| AutoSell safety could not be checked | Ask staff to inspect the server log and restore a compatible, working AutoSell integration. |
| Loot was not given to a player | The recipient's check refused `/lc give`. Resolve their message first, then rerun the grant manually. |

An incompatible or failing enabled provider blocks collection and logs
`AutoSell reward safety is unavailable`. The verified Core/AutoSell pair is
`1.0.4-834`; see [integrations](integrations.md#1mb-library-autosell). Lootbox
rechecks the provider on the next action after recovery. Restart Paper when
replacing integration JARs.

Blocked actions move no rewards and do not schedule delivery. Ground loot still
has normal despawn timers and can be collected by another eligible player.
Hoppers cannot pick up marked rewards while AutoSell is enabled, even when
`PreventHopperPlacingUnderLootChest` is disabled. These checks add no permanent
AutoSell exemption to items after a player collects them.

## Hologram Is Missing

1. Run `/lc info` and check the `Holograms` line for the hook status and detected
   CMI and CMILib versions. The [integration guide](integrations.md#cmi-and-cmilib)
   lists verified pairs.
2. Confirm both plugins are enabled and `UseHologram: true`. If the hook is
   unavailable, check the LootChest warning for the cause. Restart Paper after
   replacing either dependency.
3. After correcting the configuration or reloading CMI's holograms, run
   `/lc reload` and wait for it to finish.
4. If one Lootbox still has no display, run `/lc audit <name>` to check its
   container and hologram state. Check its `holo` field in `data.yml` or set the
   text with `/lc setholo <name> <text>`. Values such as `none`, `_`, and an empty
   string suppress the display.

## Particle Is Missing

Open `/lc edit <name>` and choose from the generated particle menu. Only particles
safe for the running Paper API are listed. If a saved value was removed or requires
extra data, Lootbox warns once and uses `Particles.fallback_particle`.

After editing particle configuration, run `/lc reload`. It rebuilds the particle
catalog and scheduled task, including changes to `Particles.enable` and
`Particles.respawn_ticks`.

## Container Is Absent

The Lootbox may be waiting for its respawn timer or may have been removed after it
was emptied. Use `/lc list`, `/lc respawn <name>`, or `/lc respawnall`. If random
spawning is enabled, check the current position with administrative tools rather
than assuming it returned to the original block.

When the log says no valid respawn location was found, review water, support block,
height, world-border, and random-radius settings.

## Seasonal World Is Unloaded

If `/lc audit <name>` reports a definition as deferred because its world is
unloaded, the definition is still saved in `data.yml`. To quiet its per-Lootbox
warning during startup and ordinary reloads, add the exact world name to
[`Quiet_Unloaded_Worlds`](configuration.md#reload-and-restart-behavior). Use
`/lc reload --warn-unloaded` to see the warnings in the server log for one reload.
When all worlds required by the definition are loaded, run `/lc reload` and use
`/lc audit <name>` to verify activation.

## Container Cannot Be Placed Nearby

Lootbox prevents supported containers from being placed next to an active saved
Lootbox location. Hopper placement and piston movement can also be blocked when
automation protection is enabled. This is expected reward-system protection.

## Empty Container Does Not Disappear

Confirm `RemoveEmptyChests: true`, then close the inventory after taking the final
item. Test with `/lc respawn <name>` and inspect the log for event exceptions. The
physical container can remain when removal settings are intentionally disabled.

## Reload Did Not Use Hand-Edited Data

With `SaveDataFileDuringReload: false`, `/lc reload` reads edited `data.yml`. With
it set to `true`, the in-memory definitions are saved first and can overwrite a
manual edit. The value read from the newly edited `config.yml` controls that same
reload, rather than taking effect one reload later. Stop Paper before major
manual data changes and keep a backup.

## Saved Definition Was Rejected

Lootbox keeps valid saved definitions active when one child in `data.yml` is
malformed. The rejected child remains present and reserved, is not replaced from
a numbered backup, and cannot be overwritten by `/lc create` or the developer
API. Run `/lc audit` for the saved-definition totals, then `/lc audit <name>` for
the exact invalid paths.

Correct the reported fields in `data.yml` with
`SaveDataFileDuringReload: false`, then run `/lc reload`. Required anchor fields
are `position.world` plus finite numeric `position.x`, `position.y`, and
`position.z`; horizontal coordinates must remain inside Minecraft's safe range,
and loaded-world Y values must fit that world's build height. Inventory keys
must resolve uniquely to slots from `0` through `26`, and their values must
remain Bukkit-serialized item stacks. A missing inventory is a valid empty
definition. Random radius must be a nonnegative integer. If a world is merely
unloaded, the definition is reported as deferred rather than malformed.

Whole-file backup recovery is reserved for YAML that cannot be parsed, contains
a Bukkit object that cannot be deserialized, or lacks a usable top-level
`chests` section. A `data.yml.invalid-<timestamp>` file therefore signals a
document-level recovery, not an ordinary per-child schema rejection.

If reload cannot safely remove every currently active container, it aborts
without publishing the candidate files. A disk-loaded candidate is copied to
`data.yml.reload-aborted-*.yml`, and already removed containers are restored from
full block-state snapshots without rerolling rewards. A conflicting block is
never overwritten during rollback; that definition remains inactive and is
reported by `/lc audit`. Restore the unavailable world or resolve the logged
cleanup error, then retry.

## Commands Are Denied

`/lc info` defaults to everyone. Other commands default to operators. Grant the
specific `lootchest.<subcommand>` permission or use `lootchest.admin`/
`lootchest.*` for trusted administrators. `/lc create`, `/lc edit`, `/lc getname`,
`/lc setpos`, and `/lc tp` must be run in-game.

## Privacy

The custom build contains neither the upstream update checker nor bStats metrics.
If another plugin reports metrics or update notices, identify the plugin name in
the message; Lootbox cannot originate either request.
