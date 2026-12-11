# ZaminShop

<p align="center">
  <strong>The all-in-one shop plugin for production Minecraft servers.</strong>
</p>

<p align="center">
  <a href="https://github.com/ZaminMC/ZaminShop/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/ZaminMC/ZaminShop?display_name=tag&sort=semver"></a>
  <a href="https://github.com/ZaminMC/ZaminShop/actions/workflows/ci.yml"><img alt="Build status" src="https://github.com/ZaminMC/ZaminShop/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Java 8 bytecode" src="https://img.shields.io/badge/bytecode-Java%208-orange">
  <img alt="Minecraft compatibility" src="https://img.shields.io/badge/Minecraft-1.8.8%20to%20latest-2ea44f">
</p>

ZaminShop is a configurable inventory shop and economy platform for Spigot and Paper servers. It is designed for servers that need more than a single hardcoded shop menu: multiple shop packs, configurable currencies, modern item definitions, strong transaction safeguards, and a GUI system that remains manageable as the server grows.

The project targets Java 8 bytecode and maintains a dedicated compatibility layer for Minecraft 1.8.8 through current Paper releases. Modern material names such as `RED_WOOL`, `LAPIS_LAZULI`, and `OAK_LEAVES` can be used in shop files while ZaminShop resolves the correct legacy material and data values where required.

## Why ZaminShop

- **One configuration model across Minecraft versions.** Native materials are used where available, with controlled compatibility mappings for legacy servers.
- **Independent shop packs.** Each pack owns its command, main menu, categories, currencies, and permissions without leaking data into another pack.
- **Flexible GUI definitions.** Configure layouts, priorities, actions, requirements, pagination, placeholders, sounds, and navigation using readable YAML.
- **Centralized transactions.** Buy and sell paths share balance checks, inventory validation, rounding rules, rollback handling, and per-player execution guards.
- **OverWatcher economy protection.** Detect dangerous price relationships across items, categories, shop packs, currencies, recipes, and conversions before they become economy exploits.
- **Runtime Shield.** Optional transaction-rate and economic-impact controls provide an additional defensive layer for busy production servers.
- **Player-focused tools.** Search, favorites, recent transactions, amount selection, bulk purchasing, bulk selling, sell GUI, confirmation menus, and player preferences are built in.
- **Provider-backed content.** Custom items, heads, spawners, and external currencies can participate in the same shop system as vanilla content.
- **Actionable validation.** Invalid materials, prices, slots, commands, references, pagination layouts, and unavailable providers are reported before players encounter broken menus.
- **Reload-safe lifecycle.** Commands, listeners, tasks, hooks, caches, menus, and open sessions are managed as part of a complete runtime snapshot.

## Requirements

- A Spigot or Paper-compatible server running Minecraft `1.8.8` or newer.
- The Java version required by the server. ZaminShop itself is compiled to Java 8 bytecode.
- At least one enabled currency provider:
  - Vault or VaultUnlocked-compatible economy
  - built-in item currency
  - experience points or experience levels
  - another supported economy integration
- PlaceholderAPI is optional and enables external placeholders in menus and ZaminShop's placeholder expansion.

Use the server implementation and Java version recommended for your Minecraft release. Modern Paper versions require a newer Java runtime even though the plugin remains Java 8 bytecode compatible.

## Installation

1. Download the latest JAR from [GitHub Releases](https://github.com/ZaminMC/ZaminShop/releases/latest).
2. Place it in the server's `plugins/` directory.
3. Install and configure at least one supported currency provider.
4. Start the server and review ZaminShop's startup validation summary.
5. Edit the generated files under `plugins/ZaminShop/`.
6. Run `/zaminshop reload` after making configuration changes.

ZaminShop ships with a complete survival shop pack so a fresh installation can be opened and tested immediately.

## Runtime Diagnostics and GUI Security

Startup and reload output uses compact component statuses so configuration failures remain visible without flooding the console. Administrators can run `/zaminshop diagnostics` to inspect the active snapshot, platform, providers, loaded content, validation state, OverWatcher findings, and active transaction count.

GUI titles are cosmetic and are never trusted for click routing. Menu actions require the exact server-side inventory reference, a live configuration snapshot, the intended viewer, and the matching session-bound inventory holder. Invalid or stale sessions are cancelled before dispatch and can be closed and logged through `security.gui` in `config.yml`.

## Shop Packs

Shop packs keep unrelated economies and game modes isolated. A survival shop, prison mine shop, donor store, and token shop can each use different commands, categories, currencies, and access rules.

```text
plugins/ZaminShop/
|-- config.yml
|-- currency.yml
|-- overwatcher.yml
|-- guis/
`-- shops/
    |-- survival_shop/
    |   |-- main.yml
    |   `-- categories/
    `-- prison_shop/
        |-- main.yml
        `-- categories/
```

A pack is defined by its own `main.yml`:

```yaml
menu_title: "&8Survival Shop"
open_command:
  - shop
currencies:
  - vault
rows: 6

items:
  'blocks':
    type: SHOP_CATEGORY
    material: GRASS_BLOCK
    slot: 21
    display-name: "&aBuilding Blocks"
    shop: building_blocks
```

Commands are checked for collisions. ZaminShop will not silently replace another shop pack's command.

## Shop Items

Shop items use readable IDs and explicit prices. A missing `buy-price` or `sell-price` disables that transaction direction; negative magic values are not required.

```yaml
menu_title: "&8Minerals"
rows: 5

pagination:
  shop-item-slots:
    - 10-16
    - 19-25
    - 28-34

items:
  'diamond':
    type: SHOP_ITEM
    material: DIAMOND
    buy-price: 225
    sell-price: 4.05
    display-name: "&bDiamond"
    lore:
      - "&7A valuable crafting material."
      - ""
      - "&aLeft-click to buy"
      - "&cRight-click to sell"

  'back':
    type: BACK
    material: BARRIER
    slot: 40
    display-name: "&cBack"
    left_click_actions:
      - "[back]"
```

Items are rendered in configuration order. Priority controls intentional slot overlap, while navigation and reserved slots remain protected from paginated shop content.

## Multi-Currency Shops

Currencies are registered once in `currency.yml`, then selected by each shop pack. This keeps provider configuration separate from shop layout and makes currency changes predictable.

```yaml
default-provider: vault

providers:
  vault:
    type: VAULT
    enabled: true
    display-name: Vault
    prefix: "$"

  coins:
    type: ITEM
    enabled: true
    display-name: Coins
    decimal-places: 0
    denominations:
      coin:
        value: 1
        item:
          material: GOLD_NUGGET
      coin-block:
        value: 9
        item:
          material: GOLD_BLOCK
```

Supported currency types include Vault, item currencies, experience, experience levels, ExcellentEconomy, CoinsEngine, GemsEconomy, MySQL-Tokens, PlayerPoints, TokenEnchant, TokenManager, and VotingPlugin.

## Modern Materials and Custom Content

Vanilla material lookup remains native on modern servers. ZaminShop only applies aliases and legacy data translation when the running server requires it.

Structured material directives keep provider-backed items readable:

```yaml
items:
  'ruby_sword':
    type: SHOP_ITEM
    material: oraxen-ruby_sword
    buy-price: 2500

  'custom_gem':
    type: SHOP_ITEM
    material: itemsadder-zamin:gem
    buy-price: 500

  'starter_blade':
    type: SHOP_ITEM
    material: mmoitems-SWORD:STARTER_BLADE
    buy-price: 1000

  'zombie_spawner':
    type: SHOP_ITEM
    material: SPAWNER-ZOMBIE
    buy-price: 15000

  'profile_head':
    type: CUSTOM
    material: head-%player_name%
    slot: 53
```

Additional directives include `nexo-<id>`, `hdb-<id>`, `texture-<value>`, `basehead-<value>`, and `placeholder-<material>`.

## Integrations

Optional integrations are detected at runtime and fail safely when their APIs are absent or not ready. Proprietary plugin JARs are not required to build ZaminShop from source.

### Items and content

- HeadDatabase
- Oraxen
- Nexo
- ItemsAdder
- MMOItems
- MythicMobs
- Slimefun
- CraftEngine
- CrackShot
- QualityArmory
- WeaponMechanics
- CustomItems
- Brewery and BreweryX
- ExecutableItems
- ExecutableBlocks

### Economy

- Vault and VaultUnlocked-compatible providers
- ExcellentEconomy
- CoinsEngine
- GemsEconomy
- MySQL-Tokens
- PlayerPoints
- TokenEnchant
- TokenManager
- VotingPlugin

### Spawners and utilities

- Built-in spawner handling
- External spawner providers through the ZaminShop runtime API
- MineableSpawners bridge support
- SilkSpawners bridge support
- PlaceholderAPI
- LangUtils

## Transaction Safety

Every purchase and sale passes through the same transaction services. The GUI does not directly mutate balances or inventories.

The transaction pipeline includes:

- per-player transaction locking
- repeated-click protection
- finite, positive price and amount validation
- safe decimal normalization
- inventory capacity checks before withdrawal
- provider result verification
- rollback handling when delivery, withdrawal, removal, or deposit fails
- sell-item identity and metadata checks
- optional low-TPS transaction circuit breaker
- configurable transaction and suspicious-activity auditing
- defensive handling for disconnects, reloads, provider failures, and stale GUI sessions

OverWatcher complements runtime checks by auditing the configured economy for dangerous buy/sell relationships. Its analysis covers shop packs, category boundaries, alternate currencies, and supported item conversions rather than checking only neighboring entries in one file.

## GUI System

The menu format is intentionally familiar to administrators who have worked with advanced menu plugins, while preserving the rules required by a real economy system.

Menus support:

- configurable rows, titles, materials, names, lore, model data, and item flags
- PlaceholderAPI and ZaminShop context placeholders
- slot ranges and priority-based overlap
- left, right, shift, and navigation actions
- click requirements and permission presentation
- dynamic and edge-aware pagination layouts
- per-page decorative items
- configurable back-history behavior
- fixed or dynamic inventory sizing where supported
- safe cancellation of shift-click, drag, number-key, offhand, double-click, drop, and creative interactions
- configurable sounds and temporary feedback states

Built-in menus remain regular YAML files under `guis/`, including search, favorites, recent transactions, sell, amount selector, bulk buy, bulk sell, confirmation, and player settings.

## Commands

Shop-pack commands and fixed-menu commands are configurable in YAML. The built-in command surface includes:

| Command | Purpose |
| --- | --- |
| `/shop` | Opens the shop pack assigned to the `shop` command. |
| `/shop search <query>` | Searches within the active shop pack. |
| `/shop favorites` | Opens the player's favorite items. |
| `/shop recent` | Opens recent purchases and sales. |
| `/shop sell` | Opens the configurable sell GUI. |
| `/shop worth` | Checks item value. |
| `/sell hand` | Sells the held item when eligible. |
| `/sell all` | Sells eligible inventory items. |
| `/zaminshop reload` | Reloads configuration and rebuilds the runtime snapshot. |
| `/zaminshop overwatcher` | Reviews OverWatcher findings and confirmations. |
| `/zaminshop blocklink ...` | Manages blocks linked to shop menus. |
| `/zaminshop language ...` | Manages the active language. |

Use `/zaminshop help` for the command list available to the current sender.

## Permissions

ZaminShop separates player and administrative permissions:

| Permission | Purpose |
| --- | --- |
| `zaminshop.player.*` | Grants all player-facing capabilities. |
| `zaminshop.admin.*` | Grants all administrative capabilities and player capabilities. |
| `zaminshop.player.shop` | Opens shop menus. |
| `zaminshop.player.search` | Uses shop search. |
| `zaminshop.player.favorite` | Manages favorites. |
| `zaminshop.player.recent` | Opens recent transactions. |
| `zaminshop.player.sell-gui` | Opens the sell GUI. |
| `zaminshop.player.shops.<shop>` | Accesses a specific shop. |
| `zaminshop.player.items.<shop>.<item>` | Accesses a specific shop item. |
| `zaminshop.admin.reload` | Reloads ZaminShop. |
| `zaminshop.admin.overwatcher` | Reviews OverWatcher output. |
| `zaminshop.admin.block-links.*` | Manages linked shop blocks. |

Individual menus, categories, items, and shop packs may define additional administrator-selected permissions.

## Validation and Diagnostics

ZaminShop validates configuration during startup and reload. A failed file is reported with its path and configuration key so one broken category does not become an unexplained player-facing failure.

Validation covers:

- malformed YAML with concise location-aware diagnostics
- duplicate IDs and commands
- invalid or unsupported materials
- unavailable required providers
- invalid, negative, non-finite, or unsafe prices
- missing category and menu targets
- inventory bounds and slot conflicts
- priority-aware overlap
- invalid pagination families and duplicate page slots
- inaccessible or version-incompatible item metadata

The startup summary reports loaded shops, loaded and skipped items, active economy, permission service, spawner provider, sounds, warnings, errors, and load time.

## Building from Source

Prerequisites:

- Git
- Maven 3.9 or newer
- JDK 17 or newer for the build toolchain

The produced plugin still targets Java 8 bytecode.

```bash
git clone https://github.com/ZaminMC/ZaminShop.git
cd ZaminShop
mvn clean verify
```

The packaged JAR is written to:

```text
target/ZaminShop-<version>.jar
```

The public build does not require a `libs/` directory or proprietary plugin JARs. Optional closed-source integrations use isolated runtime hooks.

## Quality Checks

Every pull request and push to `main` runs:

- unit and regression tests
- Java 8 bytecode and API compatibility checks
- Java 17 build verification
- Java 21 build verification
- clean package creation
- artifact upload

The test suite covers configuration parsing, material compatibility, menu behavior, pagination, transaction safety, rollback cases, provider isolation, command registration, reload behavior, database storage, and security-sensitive expression handling.

## Support and Contributing

- Report reproducible bugs through [GitHub Issues](https://github.com/ZaminMC/ZaminShop/issues).
- Request features through the provided feature request form.
- Include the server version, Java version, ZaminShop version, relevant configuration, and complete error output when reporting a problem.
- Open pull requests against `develop`; CI must pass before changes are reviewed for merge.

Before deploying an update to a production network, test the release with a copy of the server's actual plugins and configuration.

## License

ZaminShop is free software licensed under the [GNU Lesser General Public License v3.0 or later](LICENSE) (LGPL-3.0-or-later). You may use, inspect, modify, fork, and redistribute it — including on commercial servers — under those terms. Source provenance and third-party attribution are documented in [docs/PROVENANCE.md](docs/PROVENANCE.md) and [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

---

ZaminShop is maintained as a production economy system: compatibility, transaction correctness, reload safety, and predictable configuration behavior take priority over feature volume.
