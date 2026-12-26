# ZaminShop

<p align="center">
  <a href="https://github.com/ZaminMC/ZaminShop/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/ZaminMC/ZaminShop?display_name=tag&sort=semver"></a>
  <a href="https://github.com/ZaminMC/ZaminShop/actions/workflows/ci.yml"><img alt="Build status" src="https://github.com/ZaminMC/ZaminShop/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Java 8 bytecode" src="https://img.shields.io/badge/bytecode-Java%208-orange">
  <img alt="Minecraft compatibility" src="https://img.shields.io/badge/Minecraft-1.8.8%20to%2026.x-2ea44f">
</p>

ZaminShop is a free-software (LGPL-3.0-or-later), open-source inventory shop plugin for
Bukkit-derived Minecraft servers. It ships one shop: a main category menu, category files
with priced items, and the supporting menus (amount selector, confirmation, search,
favorites, recent transactions, bulk buy/sell, sell GUI). The GUI is driven by an embedded
[DeluxeMenus](https://github.com/HelpChat/DeluxeMenus)-derived menu engine that has been
modified and extended with ZaminShop commerce actions (`[zshop_*]`); the embedding history
and every deviation from upstream are documented in
[docs/third-party/deluxemenus-MODIFICATIONS.md](docs/third-party/deluxemenus-MODIFICATIONS.md).

Buying and selling run through a single transaction pipeline with per-player locking,
snapshot/rollback semantics, and money represented internally as exact integer minor units
(`CommerceMoney`), so fractional prices cannot leak in integer currencies.

## Requirements

- A Spigot, Paper, Purpur, Folia, or Leaf server. `folia-supported: true` is set and the
  engine schedules through FoliaLib on regionized servers.
- The Java runtime required by your server version (see the table below). The plugin itself
  targets Java 8 bytecode and is checked against the Java 8 API signature at build time.
- An economy provider: built-in item currency, experience, experience levels, the internal
  ZaminBalance provider, or an installed economy plugin (Vault, Essentials, PlayerPoints,
  and others — see [Currencies](#currencies)). Nothing else is strictly required.
- Optional: [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) for
  external placeholders and ZaminShop's own expansion; optional item-provider plugins for
  custom items.

## Server compatibility

Verified by booting each version headlessly with ZaminShop installed and checking plugin
enable; the method, exact build numbers, and SHA-256 of every server jar are recorded in
[docs/zaminshop/compatibility-report.md](docs/zaminshop/compatibility-report.md). Scope:
server startup and plugin enable; the sweep does not exercise GUIs, transactions, or
third-party integrations.

| Software | Versions attempted | Boot PASS | Notes |
| --- | --- | --- | --- |
| Paper | 56 (1.8.8 – 26.4.1) | 54 | 1.12 and 1.12.1 fail upstream, see [Limitations](#limitations) |
| Purpur | 43 (1.14.1 – 26.4.1) | 43 | |
| Folia | 13 (1.19.4 – 26.3) | 13 | Engine menus work via host-scheduler routing |
| Leaf | 9 (1.21.4 – 26.3) | 9 | |

Java runtime required by the server (Temurin builds were used in the sweep):

| Minecraft | Java |
| --- | --- |
| 1.8.8 – 1.11 | 8 |
| 1.12 – 1.16 | 8 or 11 |
| 1.17.0 | 16 (Paper 1.17.0 rejects Java 17) |
| 1.17.1 – 1.20.4 | 17 |
| 1.20.5 – 1.21.x | 21 |
| 26.1+ | 25 |

## Limitations

- **Paper 1.12 and 1.12.1 cannot be tested at all**: their Paperclip launchers fetch the
  vanilla jar from Mojang's retired `s3.amazonaws.com/Minecraft.Download` URL and the server
  exits before assembling. This is an upstream infrastructure failure, not a plugin
  incompatibility — Paper 1.12.2 (newer Paperclip) boots and enables ZaminShop on the same
  Java runtime. Use 1.12.2 or newer.
- **Java per version is not negotiable.** The plugin is Java 8 bytecode, but modern Paper
  releases refuse older JREs, and Paper 1.17.0 specifically rejects Java 17.
- **The compatibility matrix above covers boot only.** GUI interaction, transactions, and
  integrations were not exercised in the version sweep.
- **Goat horns on 1.19 – 1.19.2**: the `MusicInstrument` API does not exist on those
  versions, so goat-horn items are reported unsupported there and the plugin degrades
  gracefully instead of crashing during enable.
- Proprietary plugins (ShopGUIPlus, EconomyShopGUI, closed-source item plugins) are compiled
  against through isolated runtime hooks or converters; they are never required to build or
  run ZaminShop.

## Installation

1. Download the latest JAR from
   [GitHub Releases](https://github.com/ZaminMC/ZaminShop/releases/latest).
2. Drop it into the server's `plugins/` directory.
3. Install an economy plugin if you do not want the built-in item/exp/ZaminBalance
   providers — Vault is the common choice. PlaceholderAPI and item-provider plugins are
   optional and detected at runtime.
4. Start the server. Defaults (including a survival shop with 8 categories) are written to
   `plugins/ZaminShop/`.
5. Edit the files under `plugins/ZaminShop/` and run `/zaminshop reload`.

ZaminShop only registers one Bukkit command in `plugin.yml` (`/zaminshop`, aliases
`/zshop` and `/zhop`); the `/shop`, `/worth`, and `/sell` commands are registered at runtime
from configuration, so they can be relabeled or disabled in `config.yml` without conflicts.

## Configuration overview

```text
plugins/ZaminShop/
|-- config.yml             # core settings (database, commands, access, safety, limits, logging)
|-- currency.yml           # economy providers and the currency-selection menu
|-- gui-settings.yml       # click-action mapping, price lore format, shared menu defaults
|-- pricemodifiers.yml     # price modifier rules (additive/multiplicative)
|-- sell-gui.yml           # layout of the native sell GUI
|-- lang/
|   `-- en_US.yml          # all player-facing messages
|-- webhooks/
|   `-- config.yml         # Discord-compatible webhooks
`-- shops/
    |-- categories/        # one file per category (building_blocks, food, minerals, ...)
    `-- menus/             # engine menus (shop-main, category, amount-selector, search, ...)
```

`config.yml` groups (all present in the shipped file): `language`, `debug`, `database`
(SQLite default, MySQL with reconnect handling), `startup`, `commands` (labels and aliases
of `/worth` and `/sell`, including `hand`/`all`/`hand-all` subcommand aliases),
`shops.search` (mode, fuzzy, max results), `shops.recent`, `shops.bulk`, `buying`/`selling`
(GUI toggles, sell-hand/sell-all behavior), `pricing` (rounding, modifiers),
`item-matching` (metadata comparison rules), `enchantments`, `access` (disabled gamemodes
and worlds, open-other), `safety` (GUI session security, transaction locks and cooldowns,
low-TPS circuit breaker, price protection, suspicious-transaction thresholds and actions),
`limits` (optional daily/weekly sell caps), `block-links` (physical blocks that open the
shop), `integrations` (spawner provider selection), `formatting`, `logging` (transaction
log/audit), `diagnostics`, and `advanced`.

`gui-settings.yml` maps click types to commerce actions
(`left: BUY`, `right: SELL`, `shift-left: BUY_ONE`, `shift-right: SELL_ALL`,
`middle: FAVORITE`), controls buy/sell GUI switches and price lore format, and selects the
shared defaults (`shared-menu-defaults`) for the amount selector, bulk menus, and purchase
confirmation.

Shop categories are plain YAML files in `shops/categories/`:

```yaml
menu_title: "ZaminShop ➜ %zaminshop-current-category%"
rows: 5
pagination:
  shop-item-slots:
    - 10-16
    - 19-25
items:
  'coal':
    type: SHOP_ITEM
    material: COAL
    buy-price: 100
    sell-price: 1.8
```

A missing `buy-price` or `sell-price` disables that direction. Item `type` values include
`SHOP_ITEM`, `CUSTOM`, `SHOP_CATEGORY`, `SELL_ITEM`, `SEARCH_ITEM`, `FAVORITE_ITEM`,
`RECENT_ITEM`, `SELL_SLOT`, `SELL_SUMMARY`, `AMOUNT_INPUT`, `BACK`, `NEXT_PAGE`, and
`PREVIOUS_PAGE`. Materials accept modern names on modern servers, legacy names on legacy
servers, and provider directives (`oraxen-<id>`, `itemsadder-<namespace>:<id>`,
`mmoitems-<TYPE>:<ID>`, `nexo-<id>`, `hdb-<id>`, `spawner-<type>`, `head-<value>`,
`texture-<value>`).

Menus under `shops/menus/` use the engine menu format (rows, titles, items,
`click_commands`, requirements, pagination, placeholders — familiar to DeluxeMenus users).

## Currencies

Providers are registered in `currency.yml` and are selected per item with
`currency-provider: <provider-id>` (a per-shop default can also be set; unconfigured items
use `default-provider`). The `provider-priority` list orders fallbacks. Provider types
(from `EconomyType`): `VAULT` (Vault and VaultUnlocked-compatible), `ESSENTIALS`,
`INTERNAL` (bundled ZaminBalance storage), `ITEM` (physical item currency with
denominations), `EXP`, `EXP_LEVELS`, `PLAYER_POINTS`, `EXCELLENT_ECONOMY`, `GEMS_ECONOMY`,
`MYSQL_TOKENS`, `TOKEN_ENCHANT`, `TOKEN_MANAGER`, `VOTING_PLUGIN`, and `CUSTOM`.
`currency-selection` optionally shows a currency picker before the amount selector and can
remember the player's last choice.

Money is validated and stored as integer minor units per provider decimal setting; prices
with too many decimals, non-finite values, and out-of-range amounts are rejected in
`currency.yml`'s `safety` block.

## Commerce actions

Menus call ZaminShop functionality through `[zshop_*]` actions (handled by
`ZShopCommerceActions`); standard engine actions (`[message]`, `[console]`, `[player]`,
`[sound]`, `[close]`, `[openguimenu]`, `[refresh]`, `[minimessage]`, ...) are also
available.

| Action | Purpose |
| --- | --- |
| `[zshop_open] <category>` | Opens a category menu (empty target opens the main menu). |
| `[zshop_back]` | Reopens the previous menu. |
| `[zshop_category_page] <next\|prev\|first\|last\|N>` | Switches category pages on the main menu. |
| `[zshop_buy] <category> <itemId> [amount]` | Executes a buy. |
| `[zshop_sell] <category> <itemId> [amount]` | Executes a sell. |
| `[zshop_sellall] [category] [itemId]` | No arguments: opens the sell-all menu; with arguments: sells every matching item. |
| `[zshop_slot] <slot>` | Runs the commerce action bound to the item in that slot (variants: `[zshop_slot_right]`, `[zshop_slot_middle]`, `[zshop_slot_shift_left]`, `[zshop_slot_shift_right]`). |
| `[zshop_amount_selector] <buy\|sell> <category> <itemId> [amount]` | Opens the amount selector for one trade direction. |
| `[zshop_amount] <set\|add\|remove\|max> [n]` | Mutates the pending amount (`max` fills the effective maximum). |
| `[zshop_amount_input]` | Opens typed amount entry (sign or chat). |
| `[zshop_amount_buy]` / `[zshop_amount_sell]` | Executes the pending trade at the pending amount. |
| `[zshop_amount_sellall]` | Sells every matching item of the pending item. |
| `[zshop_confirm_buy]` / `[zshop_confirm_sell]` | Confirms the pending trade. |
| `[zshop_cancel_pending]` | Drops the pending trade and returns to the shop. |
| `[zshop_bulk_buy] <stacks>` / `[zshop_bulk_sell] <stacks>` | Bulk trade of N stacks. |
| `[zshop_bulk_buy_menu]` / `[zshop_bulk_sell_menu]` | Opens the bulk trade menus. |
| `[zshop_favorite_toggle] <category> <itemId>` | Toggles the item in the player's favorites. |
| `[zshop_favorites] [page] [sort]` | Opens the favorites menu. |
| `[zshop_recent] [page] [sort]` | Opens the recent-transactions menu. |
| `[zshop_search]` | Starts search input. |
| `[zshop_search_results] [page] [sort]` | Reopens the last search results. |
| `[zshop_sort_next]` / `[zshop_sort_prev]` / `[zshop_sort_reset]` | Changes list sorting. |

## Commands

| Command | Purpose |
| --- | --- |
| `/shop` | Opens the main category menu (label from `open_command` in `shops/menus/shop-main.yml`). |
| `/shop help`, `/shop search <query>`, `/shop favorites`, `/shop recent`, `/shop sell`, `/shop placeholders` | Player subcommands of the shop command. |
| `/worth` | Checks the value of the held item (label configurable via `commands.worth.labels`). |
| `/sell hand`, `/sell hand-all`, `/sell all` | Sells the held item, both hands, or all eligible inventory items (label configurable via `commands.sell.labels`, subcommand aliases in `commands.sell.subcommands`). |
| `/zaminshop` (aliases `/zshop`, `/zhop`) | Admin and player control command; `/zaminshop help` lists everything visible to the sender. |

`/zaminshop` player subcommands: `help`, `search`, `favorites`, `recent`, `sell`,
`placeholders`. Admin subcommands: `help`, `dump` (support dump), `hooks` (integration
status), `lookup`, `render` (renders a targeted chest into starter menu YAML), `check`
(shop/price checks), `reload [shop\|category <category>\|all]`, `migrate`,
`migratefrom <shopguiplus\|economyshopgui>` (converts competitor configs into ZaminShop
categories), `setprice <buy> [sell]` (updates the held item's category file),
`blocklink` (manage blocks that open the shop), price-modifier management
(`addmodifier`/`am`, `checkmodifiers`/`cm`, `resetmodifier`/`rm` and related aliases), and
`language`/`lang`.

## Permissions

Defaults are declared in `plugin.yml`.

| Permission | Default | Purpose |
| --- | --- | --- |
| `zaminshop.player.*` | — | All player permissions (children below). |
| `zaminshop.player.shop` | true | Opens shop menus. |
| `zaminshop.player.search` | true | Uses shop search. |
| `zaminshop.player.favorite` | true | Uses favorites. |
| `zaminshop.player.recent` | true | Uses recent transactions. |
| `zaminshop.player.sell-gui` | true | Opens the sell GUI. |
| `zaminshop.player.worth` | true | Uses `/worth`. |
| `zaminshop.player.buy-more` / `.sell-more` | true | Uses bulk menus. |
| `zaminshop.player.placeholders` | true | Lists placeholders with live values. |
| `zaminshop.player.bypass.gamemode` / `.bypass.world` | false | Bypasses gamemode/world restrictions. |
| `zaminshop.player.block-links` | false | Opens shops through linked blocks when permission checks are enabled. |
| `zaminshop.admin.*` | op | All admin permissions plus all player permissions. |
| `zaminshop.admin.reload` | op | Reloads configuration (scoped reloads supported). |
| `zaminshop.admin.diagnostics` | op | Creates support dumps (`/zaminshop dump`). |
| `zaminshop.admin.lookup` / `.render` | op | Item lookup / menu rendering tools. |
| `zaminshop.admin.setprice` | op | `/zaminshop setprice`. |
| `zaminshop.admin.migrate` | op | `/zaminshop migratefrom`. |
| `zaminshop.admin.check` | op | Price/shop checks. |
| `zaminshop.admin.modifier` | op | Price modifier management. |
| `zaminshop.admin.language` | op | Language management. |
| `zaminshop.admin.open-others` | op | Opens shops for other players. |
| `zaminshop.admin.block-links.*` | op | `add`, `remove`, `list`, `clear` linked blocks. |

Categories, items, and menus can define additional administrator-chosen permission
requirements in their YAML.

## Integrations

All integrations are optional, detected at runtime, and fail safely when absent. None are
required at build time; hooks load through reflection against the target plugin's own
classes.

**Economy**: Vault, VaultUnlocked-compatible providers, Essentials, ExcellentEconomy,
GemsEconomy, MySQL-Tokens, PlayerPoints, TokenEnchant, TokenManager, VotingPlugin, plus the
built-in item, experience, experience-level, and internal (ZaminBalance) providers.

**Custom items**: HeadDatabase, Oraxen, Nexo, ItemsAdder, MMOItems, MythicMobs, CraftEngine,
Slimefun, CrackShot, QualityArmory, WeaponMechanics, CustomItems, BreweryX,
ExecutableItems, ExecutableBlocks.

**Other**: PlaceholderAPI (external placeholders in and ZaminShop expansion out), LuckPerms
context support, LangUtils (localized item names), MineableSpawners and SilkSpawners bridges
(`ZaminShopMineableSpawnersBridge` / `ZaminShopSilkSpawnersBridge`), floodgate player
support, Discord-compatible webhooks (`webhooks/config.yml`), and bStats metrics
(opt-out).

## Public API

Addon developers use `net.zaminmc.zaminshop.api` (the old `com.zamin.zaminshop` namespace
is gone):

| Type | Purpose |
| --- | --- |
| `ZaminShop` | Static holder: `ZaminShop.getApi()`. |
| `ZaminShopAPI` | `getShopManager()`, `openShopDirectory(Player)`, `openShop(Player, shopId, page)`. |
| `ShopManager` | `getShops()`, `getShop(String)`, `openShopDirectory(Player)`, `openShop(Player, id, page)`. |
| `ShopCategory` | Read-only category view (`getId`, `getDisplayName`, `getItems`). |
| `ShopItem` | Read-only item view (`getId`, `getItemStack`, `getBuyPrice`, `getSellPrice`). |

`DefaultZaminShopAPI`, `DefaultShopCategory`, and `DefaultShopItem` provide the
implementations. Bukkit events: `ZaminShopPostEnableEvent`, `ShopsPostLoadEvent`,
`PlayerDataPostLoadEvent`, `ShopPreTransactionEvent` (cancellable),
`ShopPostTransactionEvent`. The API ships inside the plugin JAR; there is no separate
artifact.

## Building from source

Prerequisites: Git, Maven 3.9+, JDK 21 (used as the build toolchain; the compiler emits
Java 8 bytecode via `maven.compiler.release=8`).

```bash
git clone https://github.com/ZaminMC/ZaminShop.git
cd ZaminShop
mvn clean verify      # runs the test suite and the Java 8 API (Animal Sniffer) check
mvn clean package     # build without tests
```

The shaded plugin JAR is written to `target/ZaminShop-<version>.jar`. Bundled libraries
(item-nbt-api, SignGUI, FoliaLib, bStats) are relocated into
`net.zaminmc.zaminshop.libs.*`; see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) for
what is bundled and under which licenses. Gson is used at compile time but is provided by
the server at runtime and is not bundled.

The test suite (JUnit 5 + Mockito) covers configuration parsing, material compatibility,
menu behavior, pagination, transaction safety, rollback cases, provider isolation, command
registration, reload behavior, database storage, and security-sensitive expression
handling.

## Development and contributing

- The `develop` branch is the development branch. Every push that passes CI is tagged and
  published automatically as a `v<version>-dev.N` prerelease; dev builds are never marked
  "Latest" on GitHub.
- The `main` branch is stable. Merging into `main` cuts the stable `v<version>` release,
  which supersedes the `v<version>-dev.N` prereleases of the same base version.
- Open pull requests against `develop`. CI must pass before a change is reviewed.
- The project is developed under LGPL-3.0-or-later; contributions are accepted under the
  same license.
- Before deploying any update to production, test it with a copy of your server's plugins
  and configuration.

## License

ZaminShop is free software: you can redistribute it and/or modify it under the terms of the
[GNU Lesser General Public License](LICENSE) as published by the Free Software Foundation,
either version 3 of the License, or (at your option) any later version (LGPL-3.0-or-later).
You may use, inspect, modify, fork, and redistribute it — including on commercial servers —
under those terms, without warranty of any kind.

The menu engine is derived from DeluxeMenus (MIT, HelpChat) and has been modified;
modifications are documented in
[docs/third-party/deluxemenus-MODIFICATIONS.md](docs/third-party/deluxemenus-MODIFICATIONS.md).
Source provenance is recorded in [docs/PROVENANCE.md](docs/PROVENANCE.md), and third-party
attribution is in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
