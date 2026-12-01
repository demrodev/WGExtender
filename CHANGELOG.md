# Changelog

All notable changes to WGExtender are documented in this file.

## [1.2.0] - 2026-12-01

### Added

- Complete limits GUI (`/wgextender limits`) for groups, world overrides, numeric limits
  and WorldGuard flag policies.
- Per-world limit overrides in `limits.yml`.
- Context-aware LuckPerms meta overrides:
  max regions, region volume, total volume, allowed flags and denied flags.
- Localization system with `lang/en.yml`, `lang/ru.yml`, automatic client-locale detection
  and `/wgextender language`.
- Dedicated `limits.yml` data file, editable through the GUI without losing config comments.
- Automatic migration of limits from old `config.yml`.

### Changed

- GUI and language settings are documented in `config.yml`.
- Russian configuration and documentation were updated.
- Plugin version is now 1.2.0.

## [1.1.1] - 2026-12-01

### Added

- Per-player `/wgextender particles [on|off]` command to toggle the particle outline.
- The preference is persisted in the player's persistent data container.
- The particle outline remains enabled by default.
- Command permission reuses `wgextender.selection.visualize` (`default: true`).

## [1.1.0] - 2026-12-01

### Added

- Particle outline for the player's current WorldEdit selection.
- All twelve cuboid edges are visualized from every side.
- Automatic particle thinning for large selections with a configurable cap.
- Per-player permission `wgextender.selection.visualize`.
- Configuration section `selection-visualizer` with interval, spacing, distance,
  color and particle count settings.
- Compatibility with FastAsyncWorldEdit 2.16.3 through the standard WorldEdit API.

## [1.0.0] - 2026-11-30

First public release.

### Added

- Region count limits by LuckPerms group.
- Single region volume limits, calculated from the WorldEdit selection bounds.
- Total owned region volume limits.
- Per-group WorldGuard flag allow/deny policies with glob support.
- Group selection by highest LuckPerms weight or primary group.
- Global or per-world usage counting.
- Command guards for `/rg claim`, `/rg define`, `/rg redefine` and `/rg flag`.
- HEX, legacy ampersand, MiniMessage, hover and click message formats.
- English default configuration and messages, with Russian templates in `docs/ru`.
- `/wgextender help`, `/wgextender info` and `/wgextender reload`.
- Granular bypass permissions.
- Paper library loading through `plugin.yml`.
- GNU General Public License v3.0.

### Notes

- WorldGuard 7 does not expose region create/modify events, so WGExtender checks
  player commands before WorldGuard executes them.
- WorldGuard's own command permissions are still required; WGExtender only adds
  restrictions.
