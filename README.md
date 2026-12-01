<p align="center">
  <img src="assets/logo.png" alt="WGExtender" width="720">
</p>

# WGExtender

[![Build](https://github.com/demrodev/WGExtender/actions/workflows/build.yml/badge.svg)](https://github.com/demrodev/WGExtender/actions/workflows/build.yml)
[![SpigotMC](https://img.shields.io/badge/SpigotMC-WGExtender-orange)](https://www.spigotmc.org/resources/wgextender.141123/)
[![GitHub release](https://img.shields.io/github/v/release/demrodev/WGExtender?label=release)](https://github.com/demrodev/WGExtender/releases)
[![Paper](https://img.shields.io/badge/Paper-1.21.11-blue)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://adoptium.net/)
[![WorldGuard](https://img.shields.io/badge/WorldGuard-7.0.17-2ea44f)](https://enginehub.org/worldguard)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![GitHub issues](https://img.shields.io/github/issues/demrodev/WGExtender)](https://github.com/demrodev/WGExtender/issues)
[![GitHub stars](https://img.shields.io/github/stars/demrodev/WGExtender?style=flat)](https://github.com/demrodev/WGExtender/stargazers)

**Download:** [SpigotMC](https://www.spigotmc.org/resources/wgextender.141123/) · [GitHub Releases](https://github.com/demrodev/WGExtender/releases)

A WorldGuard addon for **Paper 1.21.11** with LuckPerms group limits, per-world and
context-aware limits, a complete in-game limits editor, localization, a particle
WorldEdit selection outline and built-in **WorldGuard Extra Flags** compatibility.
Compatible with **FastAsyncWorldEdit**.

## Features

- **Region count limit** — counts regions where the player is an owner.
- **Single region volume limit** — `(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1)`.
- **Total volume limit** — the sum of all regions owned by the player.
- **Per-group flag restrictions** — allow/deny lists for WorldGuard flags. Restrictions
  are enforced regardless of the player's standard `worldguard.region.flag.*` permissions,
  while WorldGuard's own protection checks still apply.
- **Per-world limit overrides** — different limits for `world_nether`, resource worlds, etc.
- **LuckPerms context support** — contextual group inheritance plus context-aware meta
  overrides (world, server, and any other LuckPerms context).
- **Full limits GUI** — `/wgextender limits` edits groups, world overrides, numeric limits
  and flag policies directly in-game. Changes are saved to `limits.yml`.
- **WorldGuardExtraFlags-compatible custom flags** — flight, speed, godmode, keep inventory/exp,
  teleport/join/respawn locations, entry/exit commands, effects, sounds, chat prefix/suffix,
  frostwalker, nether portals, glide, WorldEdit and chunk-unload flags. Built in when the
  original plugin is absent; attribution and the MIT license are included in
  [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
- **Localization** — bundled English and Russian files, automatic client-locale detection,
  and a personal `/wgextender language` command.
- **Particle selection outline** — draws all cuboid edges from every side, with automatic
  thinning and a per-player on/off toggle.
- **HEX, legacy `&`, MiniMessage, hover and click** support in every message.
- **Plugin libraries from `plugin.yml`** — Paper downloads and loads `commons-text`.
- Java 21, Maven, Lombok and JetBrains Annotations.

## Requirements

| Component | Version |
|---|---|
| Paper | 1.21.11 |
| Java | 21 |
| WorldGuard | 7.0.17 (latest branch for 1.21.11) |
| WorldEdit | 7.3.18 |
| FastAsyncWorldEdit | 2.16.3 (optional, replaces WorldEdit) |
| LuckPerms | 5.x |
| WorldGuardExtraFlags | optional; its flags are used when installed |

WorldGuard and LuckPerms are hard dependencies (`depend` in `plugin.yml`).
WorldGuard requires WorldEdit, or FastAsyncWorldEdit which provides the WorldEdit plugin
and API. WGExtender uses only the standard WorldEdit API for selection access.

Tested with Paper 1.21.11, WorldGuard 7.0.17, WorldEdit 7.3.18,
FastAsyncWorldEdit 2.16.3 and LuckPerms 5.5.71.

## Installation

1. Install Paper 1.21.11, WorldGuard, WorldEdit or FastAsyncWorldEdit, and LuckPerms.
2. Put `WGExtender-1.3.0.jar` into the server's `plugins` directory.
3. Start the server. Paper will download the required `commons-text` library.
4. Configure the plugin:
   - `config.yml` — group selection, localization and particle settings.
   - `limits.yml` — base groups and per-world overrides.
   - `lang/en.yml`, `lang/ru.yml` — messages.
5. Configure limits in-game with `/wgextender limits`, or edit `limits.yml`.
6. Apply manual file changes with `/wgextender reload`.

## Building

```bash
mvn clean package
```

The output jar is `target/WGExtender-1.3.0.jar`.

WorldGuard, WorldEdit and LuckPerms are `provided` dependencies and are not shaded.
`commons-text` is declared in the `libraries` section of `plugin.yml` and is loaded by Paper at runtime.

## Limits

Limit definitions live in `limits.yml`. The file is managed by `/wgextender limits`,
but can also be edited manually.

```yaml
limits:
  default:
    max-regions: 2
    max-region-volume: 10000
    max-total-volume: 20000
    flags:
      allow: [pvp, use, chest-access, greeting, farewell]
      deny: [tnt, creeper-explosion, other-explosion]

  vip:
    max-regions: 5
    max-region-volume: 50000
    max-total-volume: 150000
    flags:
      allow: ["*"]
      deny: []

world-limits:
  world_nether:
    default:
      max-regions: 1
      max-region-volume: 5000
      max-total-volume: 10000
```

- `-1` means unlimited; `0` means disabled.
- Group keys are LuckPerms group names and are case-insensitive.
- `max-regions` — maximum number of regions owned by the player.
- `max-region-volume` — maximum volume of one region.
- `max-total-volume` — maximum total volume of all owned regions.
- `flags.allow` — an empty list permits all flags except `flags.deny`; `"*"` permits all.
- `flags.deny` — always takes priority.
- Glob patterns are supported, for example `greet*`.
- Per-world overrides may contain only some values; missing values inherit from the base group.

### Limit resolution order

1. The player's LuckPerms groups are resolved using the current context.
2. The base group profile is selected from `limits.yml`.
3. A per-world override replaces matching values.
4. Optional LuckPerms meta values override the result for the current context.

### LuckPerms context/meta overrides

When `settings.use-luckperms-meta` is enabled, these context-aware meta values are
resolved through LuckPerms and override group/world limits:

| Meta key | Value |
|---|---|
| `wgextender.limit.max-regions` | integer, `-1` for unlimited |
| `wgextender.limit.max-region-volume` | long, `-1` for unlimited |
| `wgextender.limit.max-total-volume` | long, `-1` for unlimited |
| `wgextender.limit.flags.allow` | comma-separated flag names or `*` |
| `wgextender.limit.flags.deny` | comma-separated flag names or `*` |

Examples:

```text
/lp user Steve meta set wgextender.limit.max-regions 5
/lp user Steve meta set wgextender.limit.max-regions 10 world=world_nether
/lp group vip meta set wgextender.limit.max-total-volume 250000 server=survival
/lp group vip meta set wgextender.limit.flags.allow "pvp,use,greeting"
```

Meta is resolved with the player's LuckPerms `QueryOptions`, so any LuckPerms context
can be used. Contextual group inheritance is also used when selecting the base group.

## Configuration

`config.yml` contains settings, localization and the particle outline:

```yaml
settings:
  fallback-group: default
  group-selection: HIGHEST_WEIGHT # HIGHEST_WEIGHT | PRIMARY
  region-scope: GLOBAL            # GLOBAL | PER_WORLD
  enforce-redefine: true
  allow-flag-unset: true
  use-luckperms-meta: true
  debug: false

localization:
  default-language: en
  auto-detect-player-locale: true
  allow-player-language-change: true

selection-visualizer:
  enabled: true
  update-interval-ticks: 10
  spacing: 1.0
  max-particles: 512
  max-selection-distance: 128.0
  dust-color: "#00E5FF"
  dust-size: 1.0
```

### Settings

- `fallback-group` — limits used when no configured group matches.
- `HIGHEST_WEIGHT` — use the configured inherited group with the highest LuckPerms weight.
- `PRIMARY` — use the player's primary group.
- `region-scope: GLOBAL` — count regions and total volume across all worlds.
  `PER_WORLD` — count separately in the current/target world.
- `enforce-redefine` — check limits when `/rg redefine` changes bounds.
- `allow-flag-unset` — allow removing a flag that is currently forbidden.
- `use-luckperms-meta` — enable context-aware meta overrides.
- `debug` — log limit and visualizer decisions.

### Selection visualizer

- `update-interval-ticks` — refresh interval; `10` ticks is 0.5 seconds.
- `spacing` — approximate distance between particles; the effective step increases
  automatically for large selections.
- `max-particles` — particle budget per refresh.
- `max-selection-distance` — skip drawing when the player is farther than this. `0` disables.
- `dust-color`, `dust-size` — appearance of the `DUST` particles.

The outline updates after wand clicks and WorldEdit/FAWE commands. Players can toggle
their own outline with `/wgextender particles [on|off]`; the preference is stored in the
player's persistent data container and defaults to enabled.

## Limits GUI

`/wgextender limits` opens a complete editor for `limits.yml`:

- Browse configured groups and open their base limits.
- Change max regions, max region volume and max total volume.
  - Left-click: `+step`
  - Right-click: `-step`
  - Shift-click: `x10`
  - Drop: type an exact value in chat
- Edit the WorldGuard flag policy with a paginated list of all flags:
  - Green — allowed, red — denied; click to toggle.
  - Allow-all and deny-all shortcuts.
- Create and delete base groups (with confirmation).
- Open per-world overrides, create/delete them and edit the same limits per world.
- All changes are written to `limits.yml` immediately and applied without a restart.

The GUI requires `wgextender.admin.limits` (`default: op`).

## WorldGuard Extra Flags compatibility

WGExtender includes an adapted implementation of the custom flags from
**WorldGuardExtraFlags** by **isokissa3** (MIT License), with attribution preserved in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

- If **WorldGuardExtraFlags** is installed, WGExtender loads after it (`softdepend`) and
  uses its flags/handlers. No duplicate flags or handlers are registered.
- If WorldGuardExtraFlags is not installed, WGExtender registers the adapted flags and
  handlers itself.
- The flags are available in WorldGuard commands and in the WGExtender limits GUI, so
  per-group allow/deny policies apply to them automatically.

Included flags:

- `teleport-on-entry`, `teleport-on-exit`
- `command-on-entry`, `command-on-exit`
- `console-command-on-entry`, `console-command-on-exit`
- `walk-speed`, `fly-speed`, `fly`
- `keep-inventory`, `keep-exp`
- `chat-prefix`, `chat-suffix`
- `blocked-effects`, `give-effects`
- `godmode`, `respawn-location`, `join-location`
- `worldedit`, `frostwalker`, `nether-portals`
- `play-sounds`, `glide`, `chunk-unload`, `item-durability`

Flag values use the standard WorldGuard syntax. State flags use `allow`/`deny`;
`keep-inventory` and `keep-exp` are boolean flags (`true`/`false`); `glide` accepts
`allow`, `deny`, `force`, or `none`. Command flags accept comma-separated commands,
and `give-effects`/`blocked-effects`/`play-sounds` use the WorldGuardExtraFlags formats.

> **Security note:** `command-on-entry`, `command-on-exit`, `console-command-on-entry`
> and `console-command-on-exit` execute commands. Restrict these flags to trusted groups
> with WGExtender's group flag policy and do not grant their WorldGuard flag permission
> to regular players.

The adapted code is located in `me.demro.wgextender.extraflags`. The original project and
its MIT license are credited in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) and
[`LICENSES/WorldGuardExtraFlags-MIT.txt`](LICENSES/WorldGuardExtraFlags-MIT.txt).

## Commands and permissions

| Command | Description |
|---|---|
| `/wgextender help` (`/wge`, `/wgext`) | Show help |
| `/wgextender info [player]` | Show limits and current usage |
| `/wgextender particles [on\|off]` | Toggle your particle selection outline |
| `/wgextender language [auto\|en\|ru]` | Change your message language |
| `/wgextender limits` (`/wgextender gui`) | Open the limits editor |
| `/wgextender reload` | Reload configuration and messages |

| Permission | Default |
|---|---|
| `wgextender.use` | `true` |
| `wgextender.language` | `true` |
| `wgextender.selection.visualize` | `true` |
| `wgextender.admin.reload` | `op` |
| `wgextender.admin.info.others` | `op` |
| `wgextender.admin.limits` | `op` |
| `wgextender.bypass` | `false` |
| `wgextender.bypass.regions` | `false` |
| `wgextender.bypass.volume` | `false` |
| `wgextender.bypass.flags` | `false` |

Players can view their own limits without administrative permissions.
`wgextender.selection.visualize` controls both the outline and `/wgextender particles`.
WorldGuard's own permissions for `/rg claim`, `/rg define`, `/rg redefine` and `/rg flag`
are still required; WGExtender only adds restrictions.

## Localization

Messages are stored in `plugins/WGExtender/lang/*.yml`. The default files are
`lang/en.yml` and `lang/ru.yml`. Missing keys fall back to the default language.

- `localization.default-language` — language for console and unsupported client locales.
- `localization.auto-detect-player-locale` — choose the client language automatically.
- `localization.allow-player-language-change` — allow the player command.
- `/wgextender language <auto|code>` — set a personal language; stored in the player's
  persistent data container.
- Additional language files can be added to `lang/`; they are loaded automatically.

The legacy `messages.yml` is no longer used. For existing installations it can be removed
after copying any custom translations into the appropriate `lang/*.yml`.

Russian configuration templates are available at:

- [`docs/ru/config.yml`](docs/ru/config.yml)
- [`docs/ru/limits.yml`](docs/ru/limits.yml)

The Russian README is available at [`README.ru.md`](README.ru.md).

## Messages format

All language files support the same formats:

```yaml
prefix: "&#00E5FF&lWGExtender &8> "
line: "&7Legacy &f#FFFFFF &7and <gradient:#00E5FF:#7A5CFF>MiniMessage</gradient>"
hover: "<hover:show_text:'&7Hover text'>Hover me</hover>"
click: "<click:suggest_command:'/wgextender help'>Click me</click>"
```

- HEX: `&#RRGGBB` and `&x&R&R&G&G&B&B`.
- Legacy: `&0` through `&f`, plus `&l`, `&r`, etc.
- MiniMessage: `<red>`, `<gradient:...>`, `<bold>`, `<newline>`.
- Hover and click: standard MiniMessage syntax.
- Placeholders: `{prefix}`, `{player}`, `{max}`, `{current}`, `{group}`, and others.

## How it works

WorldGuard 7 does not provide region create/modify events, so WGExtender checks the
player's command before WorldGuard executes it:

- `/rg claim <id>`
- `/rg define|def|d|create`
- `/rg redefine|update|move`
- `/rg flag|f`

For claims and new regions, the plugin checks region count, single-region volume and
total volume. For redefinitions, it checks the new volume. For flag changes, it applies
the group's flag policy. Shrinking an oversized existing region is allowed.

Selection previews are handled by a separate repeating task using the standard WorldEdit
API, so wand clicks, `//pos1`, `//pos2` and FAWE selection changes are reflected
automatically.

### Limitations

- Regions created directly through the WorldGuard API by other plugins are not intercepted.
- Console commands and administrative wrappers such as `/execute as ... run rg ...`
  do not pass through `PlayerCommandPreprocessEvent`.
- WGExtender does not grant WorldGuard permissions. It only adds restrictions.
- If the command guard throws an unexpected error, the command is cancelled (fail-closed).

## Project layout

```text
me.demro.wgextender
├── WGExtender.java
├── WGExtenderBootstrap.java
├── command/WGExtenderCommand.java
├── config/ConfigManager.java
├── config/MessageService.java
├── gui/ChatInputService.java
├── gui/GuiItems.java
├── gui/GuiMenuHolder.java
├── gui/LimitsGui.java
├── limit/GroupLimit.java
├── limit/FlagPolicy.java
├── limit/LuckPermsLimitResolver.java
├── listener/RegionCommandListener.java
├── listener/RegionCommandGuard.java
├── listener/RegionCommandParser.java
├── region/RegionUsageService.java
├── region/RegionSelectionService.java
├── extraflags/ (WGEF-adapted flags, handlers and listeners)
├── visual/SelectionOutlineBuilder.java
├── visual/SelectionVisualizer.java
└── util/TextUtil.java
```

## License

Copyright (C) 2026 demrodev.

This project is licensed under the **GNU General Public License v3.0**.
See [`LICENSE`](LICENSE) for the full license text.

Third-party components and their licenses are listed in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
