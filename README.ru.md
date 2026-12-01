# WGExtender

> English documentation: [`README.md`](README.md).
> Стандартные конфиги теперь на английском; русские шаблоны находятся в
> [`docs/ru`](docs/ru). Проект распространяется по лицензии GNU GPL v3.0.

Дополнение к WorldGuard для Paper **1.21.11**: лимиты приватов по группам LuckPerms
и визуализация выделения частицами. Совместимо с **FastAsyncWorldEdit**.

## Возможности

- **Лимит количества приватов** — учитываются регионы, где игрок указан владельцем.
- **Лимит размера одного привата** — `(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1)`.
- **Лимит суммарного объёма** — сумма всех приватов игрока.
- **Ограничение флагов WorldGuard** — белый/чёрный список флагов для каждой группы. Проверка WGExtender не зависит от стандартных `worldguard.region.flag.*` прав: запрещённый группой флаг нельзя поставить, даже имея права WorldGuard. При этом WGExtender ничего не разрешает в обход WorldGuard — его собственные проверки остаются.
- **Гибкий выбор группы** — самая приоритетная группа LuckPerms (по весу) или primary-группа.
- **Контур выделения частицами** — все 12 рёбер кубоида видны со всех сторон.
  Для больших выделений количество частиц автоматически уменьшается.
  Работает с WorldEdit и FastAsyncWorldEdit.
- **Личное переключение частиц** — `/wgextender particles [on|off]`, по умолчанию
  включено и сохраняется между входами.
- **HEX, Legacy `&`, MiniMessage и Hover/Click** во всех сообщениях.
- **Библиотеки из `plugin.yml`** — Paper сам скачивает и подключает `commons-text` (раздел `libraries`).
- **Bootstrap-класс** — вся инициализация вынесена в `WGExtenderBootstrap`.
- Java 21, Maven, Lombok, JetBrains Annotations.

## Требования

| Компонент | Версия |
|---|---|
| Paper | 1.21.11 |
| Java | 21 |
| WorldGuard | 7.0.17 (последняя ветка для 1.21.11) |
| WorldEdit | 7.3.18 |
| FastAsyncWorldEdit | 2.16.3 (опционально, заменяет WorldEdit) |
| LuckPerms | 5.x |

WorldGuard и LuckPerms обязательны (`depend` в `plugin.yml`).
FAWE предоставляет WorldEdit API, поэтому работает как замена WorldEdit.

## Сборка

```bash
mvn clean package
```

Готовый файл: `target/WGExtender-1.1.1.jar`.
Maven-зависимости WorldGuard/WorldEdit/LuckPerms не шейдятся — они берутся с сервера. `commons-text` подключается Paper из `libraries`.

## Конфигурация

`config.yml`:

```yaml
settings:
  fallback-group: default
  group-selection: HIGHEST_WEIGHT # HIGHEST_WEIGHT | PRIMARY
  region-scope: GLOBAL            # GLOBAL | PER_WORLD
  enforce-redefine: true
  allow-flag-unset: true

selection-visualizer:
  enabled: true
  update-interval-ticks: 10
  spacing: 1.0
  max-particles: 512
  max-selection-distance: 128.0
  dust-color: "#00E5FF"
  dust-size: 1.0

limits:
  default:
    max-regions: 2
    max-region-volume: 10000
    max-total-volume: 20000
    flags:
      allow: [pvp, use, chest-access]
      deny: [tnt, creeper-explosion]
```

- `-1` — без ограничения, `0` — полностью запрещено.
- Ключи `limits` — имена групп LuckPerms, регистр не важен.
- `HIGHEST_WEIGHT`: среди всех групп, которые наследует игрок, выбирается настроенная группа с наибольшим весом LuckPerms. При равенстве предпочтение отдаётся primary-группе.
- `PRIMARY`: используются лимиты `primary` группы. Если для неё нет секции — `fallback-group`.
- `region-scope: GLOBAL` считает приваты во всех мирах; `PER_WORLD` — отдельно в мире, где создаётся приват.
- `flags.allow`: пустой список означает «разрешены все, кроме `deny`». `"*"` разрешает все флаги. `deny` имеет приоритет над `allow`. Поддерживаются glob-шаблоны, например `greet*`.
- `allow-flag-unset`: разрешает снять флаг, который сейчас запрещён (полезно после смены группы).
- `selection-visualizer.enabled`: рисовать контур текущего выделения частицами.
- `update-interval-ticks`: период обновления, `10` тиков = 0,5 секунды.
- `spacing`: примерное расстояние между частицами; для больших выделений шаг увеличивается.
- `max-particles`: максимальное количество частиц за обновление.
- `max-selection-distance`: не рисовать контур, если игрок слишком далеко (`0` — без проверки).
- `dust-color`, `dust-size`: цвет и размер частиц `DUST`.
- Право `wgextender.selection.visualize` (по умолчанию `true`) управляет показом контура.
- Игрок может включить или выключить контур командой `/wgextender particles [on|off]`.
  Выбор сохраняется в persistent data container игрока; по умолчанию контур включён.

## Команды и права

| Команда | Описание |
|---|---|
| `/wgextender help` (`/wge`, `/wgext`) | Справка |
| `/wgextender info [игрок]` | Лимиты и текущее использование |
| `/wgextender particles [on\|off]` | Включить/выключить контур выделения |
| `/wgextender reload` | Перезагрузка конфигурации |

| Право | По умолчанию |
|---|---|
| `wgextender.use` | `true` |
| `wgextender.admin.reload` | `op` |
| `wgextender.admin.info.others` | `op` |
| `wgextender.bypass` | `false` |
| `wgextender.bypass.regions` | `false` |
| `wgextender.bypass.volume` | `false` |
| `wgextender.bypass.flags` | `false` |
| `wgextender.selection.visualize` | `true` |

Игрок может смотреть свои лимиты без административных прав. Право
`wgextender.selection.visualize` также открывает доступ к личной команде
`/wgextender particles [on|off]`. Права WorldGuard на `/rg claim`, `/rg define`,
`/rg flag` продолжают действовать как обычно — WGExtender только добавляет
ограничения сверху.

## Сообщения

`messages.yml` поддерживает одновременно:

```yaml
prefix: "&#00E5FF&lWGExtender &8» "
line: "&7Цвет &f#FFFFFF &7и <gradient:#00E5FF:#7A5CFF>MiniMessage</gradient>"
hover: "<hover:show_text:'&7Подсказка'>Наведи на меня</hover>"
```

- HEX: `&#RRGGBB` и `&x&R&R&G&G&B&B`;
- Legacy: `&0`…`&f`, `&l`, `&r` и т.д.;
- MiniMessage: `<red>`, `<gradient:...>`, `<bold>`, `<newline>`;
- Hover: стандартный MiniMessage `<hover:show_text:'...'>...</hover>`;
- Click также работает, например `<click:suggest_command:'/wgextender help'>`.

## Как это работает

WorldGuard 7 не предоставляет событий создания/изменения региона, поэтому WGExtender проверяет команды игрока до их выполнения:

- `/rg claim <id>`;
- `/rg define|def|d|create`;
- `/rg redefine|update|move`;
- `/rg flag|f`.

Для `claim`/`define` проверяются лимит количества, размер нового региона и суммарный объём. Для `redefine` — новый размер и суммарный объём. Для `flag` — политика флагов группы.

Контур выделения строится через стандартный WorldEdit API и обновляется отдельной
задачей каждые полсекунды. Поэтому изменения через `//pos1`, `//pos2` и клики
деревянным топориком автоматически отображаются и в WorldEdit, и в FAWE.

### Ограничения подхода

- Команды, создающие регионы напрямую через WorldGuard API из других плагинов, не перехватываются.
- Команды от консоли и административные обходы (`/execute as ... run rg ...`) не проходят через `PlayerCommandPreprocessEvent`.
- Запреты WGExtender не отменяют стандартные permission-проверки WorldGuard — для работы `/rg` права WorldGuard всё равно нужны.
- При ошибке проверки команда отменяется (fail-closed), а игрок получает сообщение.

## Структура

```
me.demro.wgextender
├── WGExtender.java               — JavaPlugin
├── WGExtenderBootstrap.java      — инициализация, reload, регистрация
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
├── visual/SelectionOutlineBuilder.java
├── visual/SelectionVisualizer.java
└── util/TextUtil.java
```
