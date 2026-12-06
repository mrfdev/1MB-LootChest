# Configuration

Lootbox stores global behavior in `plugins/LootChest/config.yml`, translatable
messages and menu labels in `lang.yml`, and persistent Lootbox definitions in
`data.yml`. The folder name remains `LootChest` for update compatibility.

Lootbox owns these files directly through Paper's YAML API. Existing files are
never replaced during a normal startup, and missing defaults are added without
overwriting local values. Saves use ordered atomic file replacement. On clean
shutdown, `data.yml` is copied to the existing numbered `backups/` format and
the newest ten backups are retained. If `data.yml` cannot be parsed or its
top-level `chests` section is unusable, the damaged document is preserved as
`data.yml.invalid-<timestamp>` before the newest usable numbered backup is
restored.

A child definition that Paper's YAML loader can deserialize, but that fails the
per-chest schema, does not trigger whole-file recovery because restoring a backup
could roll back unrelated valid Lootboxes. Lootbox instead preserves that child
in `data.yml`, excludes it from runtime activation, loads valid siblings, and
reports each rejected field at startup and through `/lc audit [name]`. Automatic
saved-data migrations also skip rejected children. A broken YAML document or a
Bukkit object that cannot be deserialized is still a document-level load failure.

## General Settings

| Key | Default | Meaning |
| --- | --- | --- |
| `Debug` | `false` | Log verbose Lootbox diagnostic details. |
| `ConsoleMessages` | `true` | Enable normal plugin startup/status messages. |
| `Cooldown_Before_Plugin_Start` | `0` | Delay chest loading, in seconds, to allow worlds to load. |
| `Quiet_Unloaded_Worlds` | `[]` | Suppress per-Lootbox unloaded-world warnings at startup and on ordinary reloads for the listed world names. |
| `UseHologram` | `true` | Request holograms when CMI and CMILib are enabled and the CMI hologram API is available. Lootbox keeps this preference and retries on reload. |
| `Hologram_distance_to_chest` | `1` | Extra vertical distance in blocks above the center of the container block. |
| `RemoveEmptyChests` | `true` | Remove the physical container when it is closed empty. |
| `RemoveChestAfterFirstOpening` | `false` | Remove the physical container after its first completed opening. |
| `Destroy_Naturally_Instead_Of_Removing_Chest` | `true` | Drop the container item when a Lootbox is collected or broken. |
| `Protect_From_Explosions` | `false` | Keep Lootboxes out of explosion block removal. |
| `PreventHopperPlacingUnderLootChest` | `true` | Block automated item transfers to or from Lootboxes and direct hopper placement underneath them. The legacy key name is retained for config compatibility. |
| `Radius_Without_Monsters_For_Opening_Chest` | `0` | Require no hostile mobs within this radius; `0` disables the check. |
| `respawn_protection_time_in_second_by_default` | `0` | Default post-spawn protection from player access, plugin-initiated inventory opens, automated transfer, and explosion removal. |
| `Minimum_Number_Of_Players_For_Natural_Spawning` | `0` | Minimum online players for timed spawning. |
| `Minimum_Number_Of_Players_For_Command_Spawning` | `0` | Minimum online players for bulk command spawning. |
| `Scheduler.Chests_Per_Tick` | `1` | Maximum saved Lootboxes processed per tick during startup, reload, respawn-all, or despawn-all. |

## Rewards and Respawning

| Key | Default | Meaning |
| --- | --- | --- |
| `default_reset_time` | `10` | Default respawn interval in minutes. |
| `default_item_chance` | `100` | Default percentage chance assigned to each saved item. |
| `Max_Filled_Slots_By_Default` | `0` | Default maximum rolled slots; `0` means no extra limit. |
| `save_Chest_Locations_At_Every_Spawn` | `false` | Persist new random locations immediately after spawning. |
| `SaveDataFileDuringReload` | `false` | When true, save memory to disk before reload; when false, reload edited `data.yml`. |

Reward contents, chances, respawn time, current/anchor position, random radius,
hologram text, particle, message toggles, protection, container type, and last reset
time are stored per Lootbox in `data.yml`.

Saved definitions require a nonblank world name and finite, safe `x`, `y`, and
`z` anchor coordinates. Loaded-world Y values must also fit that world's build
height. Inventory slots must resolve unambiguously to `0` through `26` and
contain serialized Bukkit items. Missing optional legacy fields, empty
inventories, stale unused chance or inactive random-position entries, unknown
material names that use the historical `CHEST` fallback, and unknown extra
fields remain supported. Existing names may contain ordinary spaces for legacy
compatibility, but new names cannot contain whitespace. Blank names, control
characters, and periods are rejected because they are unsafe commands or YAML
paths.

## Random Spawn Safety

| Key | Default | Meaning |
| --- | --- | --- |
| `use_players_locations_for_randomspawn` | `false` | Center random spawning on an online player instead of the saved origin. |
| `allow_spawning_on_water` | `false` | Permit water spawn locations. |
| `spawn_on_non_solid_blocks` | `false` | Permit candidate locations on non-solid support blocks. |
| `Minimum_Height_For_Random_Spawn` | `0` | Lower random-spawn Y boundary. |
| `Max_Height_For_Random_Spawn` | `200` | Upper random-spawn Y boundary. |
| `WorldBorder_Check_For_Spawn` | `true` | Reject locations outside the world border. |

Random spawning does not query claim plugins. The 1MoreBlock server deliberately
places Lootboxes only in staff-selected worlds and regions.

## Particles

| Key | Default | Meaning |
| --- | --- | --- |
| `Particles.enable` | `true` | Enable chest particle tasks and the editor entry. |
| `Particles.default_particle` | `FLAME` | Particle assigned to newly created Lootboxes. |
| `Particles.fallback_particle` | `FLAME` | Safe replacement for removed, invalid, or payload-requiring saved particles. |
| `Particles.number` | `10` | Particles spawned per update. |
| `Particles.respawn_ticks` | `20` | Scheduler interval in ticks. |
| `Particles.radius` | `0.3` | Position spread on each axis. |
| `Particles.speed` | `0.05` | Paper particle extra/speed value. |

The editor list is generated from the running Paper API and includes only particles
whose data type is `Void`. This prevents options that require color, block, item,
trail, or vibration payloads from silently failing. Legacy saved names are mapped
when a safe equivalent exists.

## Legacy Falling-Package Settings

The falling-package animation was removed in build 198 because the 1MoreBlock
server does not use it and it required version-specific Minecraft internals.
Existing `Fall_Effect` configuration remains inert for rollback safety, and saved
per-chest `fall` values are migrated to `false` when data is saved.

## Timer and Notifications

Set `Timer_on_hologram.Show_Timer_On_Hologram` to `true` to show the CMI countdown.
It defaults to `false`. The MiniMessage value in `Timer_on_hologram.Format`
supports `%Hours`, `%Minutes`, `%Seconds`, `%Hsep`, `%Msep`, `%Ssep`, and
`%Hologram`.

When either optional dependency is unavailable, Lootbox keeps all non-hologram
features active and reports the integration state through `/lc info`. See the
[tested CMI/CMILib pairs](integrations.md#cmi-and-cmilib).

`respawn_notify` enables natural, command, bulk, and collection messages by
default. Set `per_world_message` to `true` to keep natural respawn messages in the
Lootbox's world. Notification text supports MiniMessage plus `[Chest]`,
`[World]`, `[x]`, `[y]`, and `[z]` where the corresponding message path
supplies them. Notifications stay on the current Paper server.

## AutoSell Collection Messages

When `1MB-CMIAPI-AutoSell` is enabled, collection checks apply automatically;
there is no Lootbox configuration toggle or permission bypass for this guard.
Customize `AutoSellCannotOpen`, `AutoSellCannotCollect`, `AutoSellBusy`,
`AutoSellUnavailable`, and `AutoSellGiveBlocked` in `lang.yml`. Missing keys are
added on upgrade while existing translations are preserved.

Marked ground rewards cannot be collected by hoppers while AutoSell is enabled,
independently of `PreventHopperPlacingUnderLootChest`. See the
[integration reference](integrations.md#1mb-library-autosell) for the guard's
scope and [troubleshooting](troubleshooting.md#autosell-blocks-loot-collection)
for retry and recovery guidance.

## Reload and Restart Behavior

Use `/lc reload` for `config.yml`, `lang.yml`, and `data.yml`. It rebuilds the
particle catalog, recreates its scheduler tasks, and respawns loaded Lootboxes in
batches. Raw file reads and durable writes run on the file worker; Bukkit item
decoding and every world operation stay on the server thread. Candidate files
are decoded without publication, then previously active physical containers are
removed in batches from full block-state snapshots. An abort restores those
snapshots without rerolling rewards and preserves the exact disk candidate as
`data.yml.reload-aborted-*.yml`. Candidate objects are published only after the
disk commit succeeds. Successful but degraded reloads report rejected, deferred,
and failed counts and point operators to `/lc audit`. The completion message is
sent only after every batch has finished.

For a seasonal world, add its exact saved world name to `Quiet_Unloaded_Worlds`
in `config.yml` and run `/lc reload`.

```yaml
Quiet_Unloaded_Worlds:
  - halloween
```

Deferred definitions stay saved in `data.yml` and still appear in the deferred
count and in `/lc audit`. Other warnings, including invalid definitions and
activation failures, still report normally. Run `/lc reload --warn-unloaded`
to show the suppressed warnings in the server log for one reload. Once all
worlds required by a saved Lootbox are loaded, run `/lc reload` to activate it.

Restart Paper after adding or removing CMI or another integration plugin.

An invalid `config.yml` or `lang.yml` fails startup without overwriting the
administrator's file. Correct the reported YAML error and restart Paper.

MiniMessage formatting is accepted throughout locale, menus, notifications, and
hologram text. Existing legacy color codes remain readable for migration.
