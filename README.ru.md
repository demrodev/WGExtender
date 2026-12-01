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

**Скачать:** [SpigotMC](https://www.spigotmc.org/resources/wgextender.141123/) · [GitHub Releases](https://github.com/demrodev/WGExtender/releases)

> English documentation: [`README.md`](README.md).

Дополнение к WorldGuard для Paper **1.21.11**: лимиты приватов по группам LuckPerms,
лимиты по мирам и контекстам LuckPerms, полный GUI-редактор лимитов, локализация,
контур выделения частицами и встроенная поддержка **WorldGuard Extra Flags**.
Совместимо с **FastAsyncWorldEdit**.

## Возможности

- Лимит количества приватов, объёма одного привата и суммарного объёма.
- Ограничения флагов WorldGuard по группам с поддержкой `allow`, `deny` и glob-шаблонов.
- Переопределения лимитов для отдельных миров.
- Контекстные meta-значения LuckPerms: мир, сервер и любые другие контексты.
- Полноценный GUI `/wgextender limits`: группы, миры, числовые лимиты и флаги.
- Локализация `lang/en.yml`, `lang/ru.yml`, автоопределение языка клиента и личная команда смены языка.
- Контур кубоида частицами со всех сторон; работает с WorldEdit и FAWE.
- Личное включение/выключение частиц командой `/wgextender particles [on|off]`.
- **WorldGuard Extra Flags**: 25 кастомных флагов встроены, если оригинальный WGEF не установлен;
  при его наличии WGExtender использует флаги WGEF. Авторство и MIT-лицензия указаны
  в [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
- HEX, Legacy `&`, MiniMessage, Hover/Click во всех сообщениях.
- Java 21, Maven, Lombok, JetBrains Annotations, GNU GPL v3.0.

## Требования

| Компонент | Версия |
|---|---|
| Paper | 1.21.11 |
| Java | 21 |
| WorldGuard | 7.0.17 |
| WorldEdit | 7.3.18 |
| FastAsyncWorldEdit | 2.16.3 (опционально, заменяет WorldEdit) |
| LuckPerms | 5.x |
| WorldGuardExtraFlags | опционально; при наличии используются его флаги |

WorldGuard и LuckPerms обязательны. FAWE предоставляет WorldEdit API и также поддерживается.

## Сборка

```bash
mvn clean package
```

Готовый файл: `target/WGExtender-1.3.0.jar`.

## Установка

1. Установите Paper 1.21.11, WorldGuard, WorldEdit или FAWE, LuckPerms.
2. Положите `WGExtender-1.3.0.jar` в `plugins`.
3. Запустите сервер. Появятся:
   - `config.yml` — настройки и локализация;
   - `limits.yml` — группы, лимиты и переопределения по мирам;
   - `lang/en.yml`, `lang/ru.yml` — сообщения.
4. Настройте лимиты через `/wgextender limits` или вручную в `limits.yml`.
5. После ручного редактирования файлов выполните `/wgextender reload`.

Старый `messages.yml` больше не используется. Пользовательские переводы нужно перенести
в `lang/*.yml`.

## Лимиты

Файл `limits.yml`:

```yaml
limits:
  default:
    max-regions: 2
    max-region-volume: 10000
    max-total-volume: 20000
    flags:
      allow: [pvp, use, chest-access]
      deny: [tnt, creeper-explosion]

world-limits:
  world_nether:
    default:
      max-regions: 1
      max-region-volume: 5000
      max-total-volume: 10000
```

- `-1` — без ограничения, `0` — запрещено.
- Ключи групп LuckPerms регистр не важен.
- В переопределении мира можно указать только часть значений — остальные наследуются.
- `flags.allow`: пустой список разрешает всё, кроме `deny`; `"*"` разрешает все флаги.
- `flags.deny` имеет приоритет над `allow`.
- Поддерживаются glob-шаблоны, например `greet*`.

### Порядок выбора лимитов

1. Группы игрока определяются с учётом контекста LuckPerms.
2. Берётся базовая группа из `limits.yml`.
3. Применяется переопределение для текущего мира.
4. Применяются контекстные meta-значения LuckPerms, если они заданы.

### Контексты и meta LuckPerms

При `settings.use-luckperms-meta: true` поддерживаются:

| Meta-ключ | Значение |
|---|---|
| `wgextender.limit.max-regions` | число, `-1` — без лимита |
| `wgextender.limit.max-region-volume` | число, `-1` — без лимита |
| `wgextender.limit.max-total-volume` | число, `-1` — без лимита |
| `wgextender.limit.flags.allow` | флаги через запятую или `*` |
| `wgextender.limit.flags.deny` | флаги через запятую или `*` |

Примеры:

```text
/lp user Steve meta set wgextender.limit.max-regions 5
/lp user Steve meta set wgextender.limit.max-regions 10 world=world_nether
/lp group vip meta set wgextender.limit.max-total-volume 250000 server=survival
/lp group vip meta set wgextender.limit.flags.allow "pvp,use,greeting"
```

Meta и наследование групп используют контекст LuckPerms игрока.

## Конфигурация

```yaml
settings:
  fallback-group: default
  group-selection: HIGHEST_WEIGHT # HIGHEST_WEIGHT | PRIMARY
  region-scope: GLOBAL            # GLOBAL | PER_WORLD
  enforce-redefine: true
  allow-flag-unset: true
  use-luckperms-meta: true

localization:
  default-language: en
  auto-detect-player-locale: true
  allow-player-language-change: true

selection-visualizer:
  enabled: true
  update-interval-ticks: 10
  max-particles: 512
  max-selection-distance: 128.0
  dust-color: "#00E5FF"
  dust-size: 1.0
```

- `HIGHEST_WEIGHT` — самая приоритетная наследуемая группа LuckPerms.
- `PRIMARY` — основная группа игрока.
- `GLOBAL` — считать приваты по всем мирам; `PER_WORLD` — отдельно по мирам.
- `default-language` — язык консоли и игроков без подходящей локали.
- `auto-detect-player-locale` — использовать язык клиента Minecraft.
- `selection-visualizer` — настройки контура частицами.

## GUI лимитов

Команда `/wgextender limits` открывает редактор `limits.yml`:

- список групп и переход к базовым лимитам;
- изменение максимального количества приватов, объёма привата и суммарного объёма:
  - ЛКМ — `+шаг`, ПКМ — `-шаг`;
  - Shift — `x10`;
  - Q (drop) — ввод точного значения в чат;
- редактор флагов WorldGuard с пагинацией:
  - зелёный — разрешён, красный — запрещён;
  - клик переключает;
  - кнопки «разрешить все» и «запретить все»;
- создание и удаление групп с подтверждением;
- переопределения по мирам: создание, редактирование и удаление;
- все изменения сразу сохраняются в `limits.yml` и применяются без рестарта.

Право: `wgextender.admin.limits` (`default: op`).

## WorldGuard Extra Flags

WGExtender включает адаптированную реализацию кастомных флагов
**WorldGuardExtraFlags** автора **isokissa3** (MIT License). Авторство и полный текст
лицензии находятся в [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) и
[`LICENSES/WorldGuardExtraFlags-MIT.txt`](LICENSES/WorldGuardExtraFlags-MIT.txt).

- Если **WorldGuardExtraFlags** установлен, WGExtender загружается после него
  (`softdepend`) и использует его флаги и обработчики, не регистрируя дубликаты.
- Если WGEF отсутствует, WGExtender сам регистрирует 25 адаптированных флагов.
- Флаги доступны в WorldGuard и в GUI WGExtender, поэтому групповые allow/deny
  ограничения работают и для них.

Флаги:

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

Значения флагов — стандартный синтаксис WorldGuard. State-флаги принимают `allow`/`deny`;
`keep-inventory` и `keep-exp` — `true`/`false`; `glide` — `allow`, `deny`, `force` или `none`.
Флаги команд принимают команды через запятую; `give-effects`, `blocked-effects` и
`play-sounds` используют форматы WorldGuardExtraFlags.

> **Безопасность:** `command-on-entry`, `command-on-exit`, `console-command-on-entry`
> и `console-command-on-exit` выполняют команды. Разрешайте их только доверенным
> группам через политику флагов WGExtender.

Адаптированный код находится в `me.demro.wgextender.extraflags`.

## Команды и права

| Команда | Описание |
|---|---|
| `/wgextender help` (`/wge`, `/wgext`) | Справка |
| `/wgextender info [игрок]` | Лимиты и текущее использование |
| `/wgextender particles [on\|off]` | Включить/выключить контур выделения |
| `/wgextender language [auto\|en\|ru]` | Сменить язык сообщений |
| `/wgextender limits` (`/wgextender gui`) | GUI настройки лимитов |
| `/wgextender reload` | Перезагрузка конфигов и сообщений |

| Право | По умолчанию |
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

## Локализация

Все сообщения находятся в `plugins/WGExtender/lang/*.yml`. По умолчанию поставляются
`en.yml` и `ru.yml`. Недостающие ключи берутся из языка по умолчанию.

- `/wgextender language auto` — автоопределение по клиенту.
- `/wgextender language en|ru` — личный язык, сохраняется в PDC игрока.
- Новые языковые файлы можно добавлять в `lang/` — они загрузятся автоматически.

Русские шаблоны конфигов:

- [`docs/ru/config.yml`](docs/ru/config.yml)
- [`docs/ru/limits.yml`](docs/ru/limits.yml)

## Как это работает

WorldGuard 7 не предоставляет событий создания/изменения региона, поэтому проверяются
команды `/rg claim`, `/rg define`, `/rg redefine` и `/rg flag` до их выполнения.
Для claim/define проверяются количество, объём региона и суммарный объём; для redefine —
новый объём; для flag — политика группы.

Контур выделения рисуется отдельной задачей через стандартный WorldEdit API, поэтому
клики топориком, `//pos1`, `//pos2` и FAWE работают автоматически.

### Ограничения

- Прямые изменения регионов через WorldGuard API из других плагинов не перехватываются.
- Команды `/execute as ... run rg ...` не проходят через `PlayerCommandPreprocessEvent`.
- WGExtender не выдаёт права WorldGuard, а только добавляет ограничения.
- При внутренней ошибке проверка команды закрывается безопасно (fail-closed).

## Лицензия

Copyright (C) 2026 demrodev. Проект распространяется по **GNU General Public License v3.0**.
Полный текст: [`LICENSE`](LICENSE).

Сторонние компоненты и их лицензии: [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
