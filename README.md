# WGExtender

[![Build](https://github.com/demrodev/WGExtender/actions/workflows/build.yml/badge.svg)](https://github.com/demrodev/WGExtender/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

A WorldGuard addon for **Paper 1.21.11** that applies **LuckPerms group limits** to protected regions.

## Features

- **Region count limit** — counts regions where the player is an owner.
- **Single region volume limit** — `(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1)`.
- **Total volume limit** — the sum of all regions owned by the player.
- **Per-group flag restrictions** — configurable allow/deny lists for WorldGuard flags.
  Restrictions are enforced by WGExtender regardless of the player's standard
  `worldguard.region.flag.*` permissions, while WorldGuard's own protection checks still apply.
- **Flexible group selection** — highest LuckPerms group weight or primary group.
- **HEX, legacy `&`, MiniMessage, hover and click** support in every message.
- **Plugin libraries from `plugin.yml`** — Paper downloads and loads `commons-text` automatically.
- **Bootstrap class** — startup and reload logic lives in `WGExtenderBootstrap`.
- Java 21, Maven, Lombok and JetBrains Annotations.

## Requirements

| Component | Version |
|---|---|
| Paper | 1.21.11 |
| Java | 21 |
| WorldGuard | 7.0.17 (latest branch for 1.21.11) |
| WorldEdit | 7.3.18 |
| LuckPerms | 5.x |

WorldGuard and LuckPerms are hard dependencies (`depend` in `plugin.yml`).
WorldGuard also requires WorldEdit.

Tested with Paper 1.21.11, WorldGuard 7.0.17, WorldEdit 7.3.18 and LuckPerms 5.5.71.

## Installation

1. Install Paper 1.21.11, WorldGuard, WorldEdit and LuckPerms.
2. Put `WGExtender-1.0.0.jar` into the server's `plugins` directory.
3. Start the server. Paper will download the required `commons-text` library.
4. Edit `plugins/WGExtender/config.yml` and `plugins/WGExtender/messages.yml`.
5. Apply changes with `/wgextender reload`.

## Building

```bash
mvn clean package
```

The output jar is `target/WGExtender-1.0.0.jar`.

WorldGuard, WorldEdit and LuckPerms are `provided` dependencies and are not shaded.
`commons-text` is declared in the `libraries` section of `plugin.yml` and is loaded by Paper at runtime.

## Configuration

The default configuration is English. A Russian template is available at
[`docs/ru/config.yml`](docs/ru/config.yml).

```yaml
settings:
  fallback-group: default
  group-selection: HIGHEST_WEIGHT # HIGHEST_WEIGHT | PRIMARY
  region-scope: GLOBAL            # GLOBAL | PER_WORLD
  enforce-redefine: true
  allow-flag-unset: true
  debug: false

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
```

### Settings

- `fallback-group` — limits used when no configured group matches the player.
- `HIGHEST_WEIGHT` — among all LuckPerms groups inherited by the player, use the
  configured group with the highest LuckPerms weight. The primary group wins ties.
- `PRIMARY` — use the player's primary group. If it has no section, use `fallback-group`.
- `region-scope: GLOBAL` — count regions and total volume across all worlds.
  `PER_WORLD` — count separately in the world where the region is created.
- `enforce-redefine` — check limits when `/rg redefine` changes a region's bounds.
- `allow-flag-unset` — allow removing a flag that is currently forbidden. This helps
  players clean up flags after a group change.
- `debug` — log limit decisions to the server console.

### Group limits

- `-1` means unlimited; `0` means disabled.
- Group keys are LuckPerms group names and are case-insensitive.
- `max-regions` — maximum number of regions owned by the player.
- `max-region-volume` — maximum volume of one region.
- `max-total-volume` — maximum total volume of all owned regions.
- `flags.allow` — an empty list permits all flags except `flags.deny`.
  `"*"` permits all flags.
- `flags.deny` — always takes priority over `flags.allow`.
- Glob patterns are supported, for example `greet*`.

## Using Russian configuration files

Russian templates are included in [`docs/ru`](docs/ru):

- [`docs/ru/config.yml`](docs/ru/config.yml)
- [`docs/ru/messages.yml`](docs/ru/messages.yml)

To use them, replace `plugins/WGExtender/config.yml` and
`plugins/WGExtender/messages.yml` with the Russian files, then run
`/wgextender reload` or restart the server.

The Russian README is available at [`README.ru.md`](README.ru.md).

## Commands and permissions

| Command | Description |
|---|---|
| `/wgextender help` (`/wge`, `/wgext`) | Show help |
| `/wgextender info [player]` | Show limits and current usage |
| `/wgextender reload` | Reload configuration and messages |

| Permission | Default |
|---|---|
| `wgextender.use` | `true` |
| `wgextender.admin.reload` | `op` |
| `wgextender.admin.info.others` | `op` |
| `wgextender.bypass` | `false` |
| `wgextender.bypass.regions` | `false` |
| `wgextender.bypass.volume` | `false` |
| `wgextender.bypass.flags` | `false` |

Players can view their own limits without administrative permissions.
WorldGuard's own permissions for `/rg claim`, `/rg define`, `/rg redefine` and
`/rg flag` are still required; WGExtender only adds restrictions on top.

## Messages

`messages.yml` supports all formats at once:

```yaml
prefix: "&#00E5FF&lWGExtender &8> "
line: "&7Legacy &f#FFFFFF &7and <gradient:#00E5FF:#7A5CFF>MiniMessage</gradient>"
hover: "<hover:show_text:'&7Hover text'>Hover me</hover>"
click: "<click:suggest_command:'/wgextender help'>Click me</click>"
```

- HEX: `&#RRGGBB` and `&x&R&R&G&G&B&B`.
- Legacy: `&0` through `&f`, plus `&l`, `&r`, etc.
- MiniMessage: `<red>`, `<gradient:...>`, `<bold>`, `<newline>`.
- Hover: standard MiniMessage `<hover:show_text:'...'>...</hover>`.
- Click: standard MiniMessage `<click:...>`.
- Placeholders: `{prefix}`, `{player}`, `{max}`, `{current}`, `{group}`, and others.

The default English message file is `src/main/resources/messages.yml`.
The Russian template is `docs/ru/messages.yml`.

## How it works

WorldGuard 7 does not provide region create/modify events, so WGExtender checks
the player's command before WorldGuard executes it:

- `/rg claim <id>`
- `/rg define|def|d|create`
- `/rg redefine|update|move`
- `/rg flag|f`

For claims and new regions, the plugin checks region count, single-region volume
and total volume. For redefinitions, it checks the new volume. For flag changes,
it applies the group's flag policy. Shrinking an oversized existing region is
allowed so players can recover after a group change.

### Limitations

- Regions created directly through the WorldGuard API by other plugins are not intercepted.
- Console commands and administrative command wrappers such as
  `/execute as ... run rg ...` do not pass through `PlayerCommandPreprocessEvent`.
- WGExtender does not grant WorldGuard permissions. It only adds restrictions.
- If the guard throws an unexpected error, the command is cancelled (fail-closed)
  and the player receives an error message.

## Project layout

```text
me.demro.wgextender
├── WGExtender.java               — JavaPlugin entry point
├── WGExtenderBootstrap.java      — initialization, reload, listener registration
├── command/WGExtenderCommand.java
├── config/ConfigManager.java
├── config/MessageService.java
├── limit/GroupLimit.java
├── limit/FlagPolicy.java
├── limit/LuckPermsLimitResolver.java
├── listener/RegionCommandListener.java
├── listener/RegionCommandGuard.java
├── listener/RegionCommandParser.java
├── region/RegionUsageService.java
├── region/RegionSelectionService.java
└── util/TextUtil.java
```

## License

Copyright (C) 2026 demrodev.

This project is licensed under the **GNU General Public License v3.0**.
See [`LICENSE`](LICENSE) for the full license text.

WGExtender is free software: you can redistribute it and/or modify it under
the terms of the GNU General Public License as published by the Free Software
Foundation, version 3 of the License.

WGExtender is distributed in the hope that it will be useful, but **without
any warranty**, without even the implied warranty of merchantability or fitness
for a particular purpose. See the GNU General Public License for more details.
