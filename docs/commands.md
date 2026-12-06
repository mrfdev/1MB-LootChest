# Commands

The registered command is `/lootchest`; `/lc` is its short alias. Action
subcommands use the matching `lootchest.<subcommand>` permission. `/lc info`
defaults to everyone; other command permissions default to server operators
unless explicitly granted. `/lc` and `/lc help` display help without a permission
check.

| Command | Context | Description |
| --- | --- | --- |
| `/lc` or `/lc help` | Console/player | Show the configured help list. |
| `/lc audit [name]` | Console/player | Inspect lifecycle state plus saved-definition validation, or show details for one active, rejected, deferred, or activation-failed definition without changing state. Active player-facing chest names are clickable shortcuts to `/lc tp <name>`. |
| `/lc info` | Console/player | Show the version, build and source, Paper and Java build targets, current CMI hologram status, and player guide link. |
| `/lc create <name>` | Player | Register the filled supported container being targeted and open its editor. Names cannot contain spaces, control characters, or periods, and rejected saved names remain reserved. |
| `/lc edit <name>` | Player | Open the graphical editor. |
| `/lc copy <source> <destination>` | Console/player | Copy settings and rewards into an existing Lootbox. |
| `/lc give <name> <player>` | Console/player | Roll that Lootbox's configured contents into an online player's inventory after the recipient's AutoSell safety check allows delivery; overflow drops nearby. |
| `/lc getname` | Player | Identify the targeted Lootbox. |
| `/lc list` | Console/player | List loaded internal Lootbox names. In-game names are clickable and open their editor. |
| `/lc locate` | Console/player | List available boxes with natural location announcements enabled. |
| `/lc respawn <name>` | Console/player | Force one Lootbox to respawn. |
| `/lc respawnall [world]` | Console/player | Force every Lootbox, optionally in one world, to respawn. |
| `/lc despawn <name>` | Console/player | Hide one physical container while retaining its saved definition. |
| `/lc despawnall [world]` | Console/player | Hide all physical containers, optionally in one world. |
| `/lc remove <name>` | Console/player | Permanently delete the saved Lootbox definition and its display. |
| `/lc reload [--warn-unloaded]` | Console/player | Reload configuration, locale, and chest data, then respawn loaded boxes. The optional flag shows unloaded-world warnings in the server log for this reload, including worlds listed in `Quiet_Unloaded_Worlds`. |
| `/lc randomspawn <name> <radius>` | Console/player | Set the random spawn radius and respawn the box. Use `0` to return it to its saved origin. |
| `/lc maxfilledslots <name> <number>` | Console/player | Limit how many reward slots can be populated; use `0` for no limit. |
| `/lc setholo <name> <text>` | Console/player | When `UseHologram` is enabled, save MiniMessage-capable hologram text and refresh the display if the hook is available. Use `none` to hide that box's hologram. |
| `/lc setpos <name>` | Player | Move the Lootbox origin to the player's current block and facing. |
| `/lc setprotection <name> <seconds>` | Console/player | Set post-spawn interaction protection. |
| `/lc settime <name> <minutes>` | Console/player | Set the respawn interval in minutes and force a respawn. |
| `/lc tp <name>` | Player | Teleport to the Lootbox's current location. |

## Editor Workflow

`/lc create` and `/lc edit` expose menus for contents, item chances, respawn time,
container type, particle, copying, and per-box message toggles. Text supplied
to `/lc setholo` accepts MiniMessage colors such as `<gold>` and hex colors such as
`<#f9e2af>`.

Help displays the configured list from `lang.yml`, including commands the sender
cannot execute. Subcommand names are offered by tab completion to every sender;
argument suggestions, including internal chest names, require the corresponding
subcommand permission. Execution checks that permission or an administrative
override.

`/lc give` sends success messages only after allowed delivery. If AutoSell is on,
busy, or unavailable, no rewards are moved and the recipient receives guidance.
The sender must run the command again after the recipient can collect safely;
Lootbox does not queue an automatic retry. See [integration behavior](integrations.md#1mb-library-autosell).
