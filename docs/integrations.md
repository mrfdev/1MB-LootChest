# Integrations

All integrations are optional unless the corresponding feature is required.

## CMI and CMILib

This 1MoreBlock edition creates transient holograms when `UseHologram` is
enabled, both CMI and CMILib are enabled, and the CMI hologram API is available.
CMI keeps these holograms in its runtime registry.

The following version pairs are recorded in the release metadata. Other pairs
can start without a version warning whenever their hologram API works.

| CMI runtime | CMILib runtime | Paper 26.3 smoke builds |
| --- | --- | --- |
| `9.8.11.0` | `1.6.1.0` | 241 and 256 |
| `9.8.11.2` | `1.6.1.3` | 256 |
| `9.8.12.0` | `1.6.1.3` | 257 |
| `9.8.12.0` | `1.6.1.4` | 263 |

The public CMI `9.8.6.4` and CMILib `1.5.9.6` APIs are used to compile. The
verification records cover [Paper 263](releases/compatibility-2026-11-26.md),
[Paper 257](releases/cmi-holograms-2026-11-22.md), and
[Paper 256](releases/cmi-holograms-2026-11-19.md).

CMI and CMILib are Maven `provided` dependencies and Paper soft dependencies.
Neither jar is bundled into Lootbox. Both may be omitted when holograms are not
needed; chests, loot, particles, commands, data, reload, and respawn continue to
work. `/lc info` reports whether the integration is active and the actual runtime
versions.

If the requested integration is unavailable or the API fails, Lootbox logs the
reason once and continues without holograms. The `UseHologram` preference remains
in effect, so `/lc reload` can retry after the API recovers.

Restart Paper after installing or replacing CMI/CMILib so plugin load order and
hologram hooks are established normally.

CMI 9.8.11.0 restores floating `ICON:` items; `SICON:` keeps an item fixed to
the hologram. Floating items can occupy multiple text lines, so leave a blank
`_` line above them when needed. Existing icons are not rewritten automatically.
Check their spacing in a player client after upgrading.

Lootbox chat, `/lc list` click-to-edit links and `/lc audit` teleport links use
Paper Adventure components directly. They do not use CMILib `RawMessage`.
CMILib 1.6.1.0's new Paper message backend therefore does not change that
Lootbox code path. CMI's own raw messages still need an in-game click/hover check.

After `/cmi hologram reload` or `/cmi reload holograms`, run `/lc reload`.
CMI rebuilds its registry from permanent definitions and can discard third-party
transient entries. A normal server restart establishes them in plugin load order.

## 1MB-Library AutoSell

Lootbox optionally integrates with `1MB-CMIAPI-AutoSell`. The verified runtime
pair is `1MB-Lib-Core` and `1MB-Lib-AutoSell` version `1.0.4-834`. AutoSell's
public `RewardDeliveryGuard.preview(Player)` and
`prepare(Player, MANUAL_CLAIM, "LootChest")` methods are checked on the server
thread for the actual recipient UUID on every action. No username lookup,
player-data file read, command dispatch or cached player decision is used.

AutoSell's public API is not published in a Maven repository. The small optional
bridge resolves only those public methods and `RewardDeliveryDecision` accessors
through AutoSell's class loader. It checks their signatures and fails closed
when an active plugin has an incompatible API or throws an error. No library
classes are bundled, and no private AutoSell or Paper internals are used in
production. The runtime test probe alone seeds temporary synthetic profiles.

While AutoSell is on, opening, inventory interactions, breaking, `/lc give`, and
direct player delivery are refused before moving loot. The opening message says:

> You cannot open this LootChest yet because AutoSell is on. Run "/autosell toggle" to turn it off, then try again.

The check repeats for clicks, shift-click, drag, double-click, number keys,
offhand, dropping and creative actions in an already open Lootbox. AutoSell's
pending safe-off save or transaction also blocks collection until the player
retries and the provider allows it. No automatic reward retry or automatic
delivery mode is used. Give-command success messages are sent only after an
allowed delivery.

Loot dropped by breaking, direct-delivery overflow, or dropping while the
Lootbox is open carries a persistent marker on the **item entity**. The reward's
ItemStack, PDC and components are unchanged. Players with AutoSell on cannot pick
up marked loot; repeated pickup messages are limited to one every two seconds.
While AutoSell is installed and enabled, merging marked drops into ordinary
drops and hopper pickup of marked drops are blocked to preserve that identity.
Ordinary chests and unmarked drops are unaffected. Without AutoSell, normal
collection and hopper behavior remain available.

This is protection at collection time. After a player safely takes loot, they
must store it before deliberately enabling AutoSell again. Items dropped outside
the Lootbox after collection, existing ground items from older versions, and
third-party plugins that replace item entities do not acquire this marker.
Normal loot despawn timers and other players' authorized collection still apply.

## Bolt

Bolt `1.2.37` is the current compatibility target. Bolt is a Paper soft
dependency and runs as a separate server plugin.

Lootbox handles protected opens and breaks through Paper's event contract. Its
container lifecycle handlers run after normal protection checks and ignore events
that Bolt has cancelled. An unauthorized Bolt action therefore cannot mark a
Lootbox opened, collect its rewards, remove it, or start its respawn lifecycle.

Revalidate a locked Lootbox with an unauthorized account whenever Bolt or Paper is
updated.

## Other Protection Plugins

This edition has no direct WorldGuard, Residence, Factions, FactionsX, Towny,
GriefPrevention, or Lootin integration. Random spawn locations are controlled by
the normal Lootbox world, radius, height, terrain, water, and world-border rules.

WorldGuard may remain installed for the server's regions, but Lootbox neither
queries its API nor declares it as a dependency. The 1MoreBlock deployment places
randomized Lootboxes only in staff-selected WorldGuard regions.

PlotSquared may remain installed. Lootbox has no PlotSquared API integration, and
the 1MoreBlock deployment does not place Lootboxes in plot worlds.

## World Managers

Multiverse-Core `5.8.2` is the current compatibility target. It is a soft
dependency for world load ordering. A Lootbox is loaded only when its saved
world is available. Use `Cooldown_Before_Plugin_Start` when a world manager loads
worlds after plugins.

## Vault

Vault may remain installed for the wider 1MoreBlock plugin stack. Lootbox does not
currently call Vault economy, chat, or permissions APIs, so it has no direct Maven
or Paper dependency on Vault.

## PlaceholderAPI

Lootbox does not register or require PlaceholderAPI placeholders.
