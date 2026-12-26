# DeluxeMenus embedding — provenance & modifications

This file records how the DeluxeMenus menu engine was embedded into ZaminShop, what was
removed, and every functional deviation from upstream. It complements
[`deluxemenus-LICENSE.txt`](./deluxemenus-LICENSE.txt) (the upstream MIT license text).

## Source

- Upstream project: DeluxeMenus by HelpChat (extended_clip), https://github.com/HelpChat/DeluxeMenus
- License: MIT (full text in `docs/third-party/deluxemenus-LICENSE.txt`)
- Pinned upstream revision: `bac8d8d2c92a`
- Snapshot actually checked out and embedded from `/home/z/my-project/work/deluxemenus/`:
  commit `20d483d55cadc601c68eed61a76cc21385e40a30` (the working copy's history was rewritten
  with UUID commit messages; it is the tree referenced by the pin above, and its content is
  the basis of every change listed here)
- 89 upstream Java files; 68 were kept, 21 deleted (list below), 2 new files added
  (`utils/ModernItemMetaReflect.java`, `dupe/marker/impl/NBTMenuItemMarker.java`) — 70 files
  total.

## Relocation

All files were copied from `com/extendedclip/deluxemenus/...` to
`src/main/java/net/zaminmc/zaminshop/libs/deluxemenus/...` (preserving the subpackage
structure: `action`, `cache`, `config`, `cooldown`, `dupe`, `events`, `hooks`, `listener`,
`menu`, `persistentmeta`, `requirement`, `utils`). Every `package` declaration and internal
`import` referencing `com.extendedclip.deluxemenus` was rewritten to
`net.zaminmc.zaminshop.libs.deluxemenus`. Imports of external libraries (org.bukkit,
net.kyori, me.clip, com.google, net.md_5, org.jetbrains, etc.) were left untouched.

Nothing was added to the ZaminShop `pom.xml`: the engine compiles against the existing
compile/provided dependencies (spigot-api 1.20.4, paper-api 1.20.4, VaultAPI, placeholderapi,
HeadDatabase-API, oraxen, nexo, bungeecord-chat, item-nbt-api, gson, FoliaLib, ...). The
engine was not committed; all changes are left uncommitted in the `wip/single-shop-conversion`
worktree.

## Deleted files (21) and reasons

| File (under the engine root) | Reason |
| --- | --- |
| `command/DeluxeMenusCommand.java` | `/dm` command tree removed — ZaminShop provides its own commands (per embedding policy). Also used Paper lifecycle API (`LifecycleEvents`) unavailable on the compile classpath. |
| `command/subcommand/DumpCommand.java` | `/dm` command tree removed. |
| `command/subcommand/ExecuteCommand.java` | `/dm` command tree removed. |
| `command/subcommand/HelpCommand.java` | `/dm` command tree removed. |
| `command/subcommand/ListCommand.java` | `/dm` command tree removed (also heavy Adventure text usage). |
| `command/subcommand/MetaCommand.java` | `/dm` command tree removed. |
| `command/subcommand/OpenCommand.java` | `/dm` command tree removed. |
| `command/subcommand/RefreshCommand.java` | `/dm` command tree removed. |
| `command/subcommand/ReloadCommand.java` | `/dm` command tree removed. |
| `command/subcommand/SubCommand.java` | `/dm` command tree removed. |
| `placeholder/Expansion.java` | PAPI expansion and its own `%deluxemenus_<menu>%` placeholder namespace — ZaminShop owns placeholder registration. |
| `updatechecker/UpdateChecker.java` | Phones home to SpigotMC to compare versions — removed per embedding policy (ZaminShop handles its own update checks). |
| `utils/DumpUtils.java` | Only used by the deleted `DumpCommand` (verified by grep). |
| `hooks/CraftEngineHook.java` | Imports `net.momirealms.craftengine.*` — dependency not in ZaminShop's pom. ZaminShop will re-add such hooks through its own provider layer. |
| `hooks/EcoItemsHook.java` | EcoItems API not in ZaminShop's pom. |
| `hooks/ExecutableBlocksHook.java` | SCore API not in ZaminShop's pom. |
| `hooks/ExecutableItemsHook.java` | SCore API not in ZaminShop's pom. |
| `hooks/HeadDBHook.java` | `io.github.silentdevelopment.headdb` (Silent's HeadDB) API not in ZaminShop's pom; only `com.arcaniax:HeadDatabase-API` is present. |
| `hooks/ItemsAdderHook.java` | ItemsAdder API not in ZaminShop's pom. |
| `hooks/MMOItemsHook.java` | MMOItems/MythicLib API not in ZaminShop's pom. |
| `hooks/SimpleItemGeneratorHook.java` | SimpleItemGenerator API not in ZaminShop's pom. |

Kept hooks (compile deps exist in the pom): `ItemHook`, `BaseHeadHook`, `NamedHeadHook`,
`TextureHeadHook`, `HeadDatabaseHook` (`me.arcaniax.hdb`), `NexoHook`, `OraxenHook`,
`VaultHook`. References to the deleted hooks were removed from
`DeluxeMenus#setUpItemHooks()`.

## Java 8 language backport

`maven.compiler.release=8` + animal-sniffer `java18` signature (runs during `verify`) — all
verified clean:

- `List.of(...)` → `Arrays.asList(...)` / `Collections.emptyList()` (`DataType`, `Constants`,
  `MenuOptions`, `VersionHelper`)
- `Collectors.toUnmodifiableMap(...)` → `Collectors.toMap(...)` (with `LinkedHashMap` or a
  merge function: `DeluxeMenus.MATERIALS`, `DataAction.BY_NAME`)
- `Map.entry(k, v)` → `new AbstractMap.SimpleEntry<>(k, v)` (`Menu#getPathSortedMenus`,
  `DebugLevel.LEVELS`)
- `Optional.isEmpty()` → `!isPresent()` (`Menu`, `MenuHolder`, `PlayerListener`,
  `ClickActionTask`, `MenuItem`, `HasItemRequirement` follow-ups)
- `List.getFirst()` → `get(0)` (`RegistrableMenuCommand`)
- `String.strip()` → `trim()` (`DeluxeMenusConfig#addEnchantmentsOptionToBuilder`)
- `String.isBlank()` → `trim().isEmpty()` (`ClickActionTask` LOG action)
- `var` → explicit type (`ClickAction#getDelay`)
- Pattern-matching `instanceof` → cast (`SkullUtils`, `RegistrableMenuCommand`)
- `Matcher#appendReplacement(StringBuilder)` → `StringBuffer` (the StringBuilder overload is
  Java 9+) in `StringUtils#legacyColor`
- `Objects.requireNonNullElse` → ternary (`MenuItem` lore)
- No records / switch expressions / text blocks were present upstream.

## Adventure (kyori) removal — legacy-safe text handling

ZaminShop must run on Spigot 1.8.8 where any loaded class referencing `net.kyori.adventure`
fails to link. Zero classes under the engine root import `net.kyori` anymore (verified with
grep; the only textual mention is a javadoc comment explaining the shim).

- `utils/AdventureUtils.java` was rewritten as a legacy shim keeping the engine's entry
  points: `sendJson(CommandSender, String)` parses component JSON via
  `net.md_5.bungee.chat.ComponentSerializer` and sends it with
  `Player#spigot()#sendMessage(BaseComponent[])` (available on every supported Spigot version
  from 1.8.8), falling back to raw text on parse failure; `broadcast(String)` and
  `broadcastJson(String)` send to online players. `[json]`/`[jsonbroadcast]` actions route
  through it.
- `utils/Messages.java` now stores legacy section-coded strings (`§6§lDeluxe§eMenus`,
  ...) with identical message names/placeholder tokens; `message()` returns `String`.
- `utils/StringUtils.java`: `color(String)` returns the `&`→`§`-translated string;
  `colorItemText(String, boolean)` keeps the upstream signature but the
  `suppressDefaultItalics` flag is a no-op on legacy (legacy `setDisplayName(String)` text is
  non-italic by default). The `legacy(Component)` serializer was removed.
- `Menu` inventory titles use `Bukkit.createInventory(holder, type/size, String title)`.
- `MenuItem` / `MenuHolder` use `ItemMeta.setDisplayName(String)` /
  `setLore(List<String>)` (deprecated on 1.20, functional on 1.8.8+).
- `[minimessage]` / `[minibroadcast]` actions no longer parse MiniMessage tags (kyori
  MiniMessage is Paper-only); the text is treated as a legacy `&`-coded string.
  `[actionbar]` sends through the bungee `ChatMessageType.ACTION_BAR` channel on 1.9+ and
  falls back to a plain chat message on 1.8.8.
- Menu config text is treated as legacy `&`-coded strings throughout.

## Paper-only / modern-only API guards

- `io.papermc.paper` imports: none remain (the lifecycle command registrar was in the deleted
  command tree; grep for `io.papermc` is clean).
- `DeluxeMenus#getPluginMeta()` (Paper-only, absent from the compile classpath) →
  `getDescription().getVersion()` in `DeluxeMenusConfig`.
- `ItemMeta.getCustomModelDataComponent()` (1.21.4+), `setTooltipStyle`/`setItemModel`
  (1.21.2+), `setHideTooltip`/`setEnchantmentGlintOverride`/`setRarity` (1.20.5+): these
  methods do not exist on the Spigot/Paper 1.20.4 compile classpath either, so
  `utils/ModernItemMetaReflect.java` (new file) provides reflection bridges that no-op when
  the API is missing — semantically correct because the corresponding item components did not
  exist in those Minecraft versions.
- `RegistryUtils` iterates a registry via a reflective `Registry#getKey(T)` (missing from
  Spigot 1.20.4) and `NamespacedKey#getKey()`; `SoundUtils` uses `Sound.valueOf` below 1.21.3
  and the registry path only on 1.21.3+ (when `Sound` became an interface); banner
  `PatternType` uses `valueOf` below 1.20.5 and `Registry.BANNER_PATTERN` above.
- Armor trim resolution is gated on `>= 1.19.4` (`VersionHelper#hasArmorTrim`).
- Head hooks (`NamedHeadHook`/`TextureHeadHook`/`BaseHeadHook`/`HeadDatabaseHook`) are only
  registered when `VersionHelper#hasPaperProfileApi()` (>= 1.16.5) — they rely on
  `Material.PLAYER_HEAD` and the Paper `PlayerProfile` API. `SkullUtils` accesses the Paper
  profile API reflectively (Spigot-api shadows shared Bukkit classes on the compile
  classpath) with a `setOwningPlayer` fallback.
- `Constants.INVENTORY_ITEM_ACCESSORS` selects `getItemInMainHand`/`getItemInOffHand`
  accessors on 1.9+ and `getItemInHand` on 1.8.x at class-init time, so the modern method
  references are never bootstrapped on a legacy server.
- `ItemUtils`: `hasArmorMeta` (`instanceof ArmorMeta`) gated on >= 1.13 (a `instanceof`
  against a missing class throws `NoClassDefFoundError`), `isShield` gated on >= 1.9,
  water bottles use `setBasePotionData(new PotionData(PotionType.WATER))` (works 1.9 through
  current; `setBasePotionType` is 1.20.5+ only).
- `MenuItem` gates `instanceof Damageable` (>= 1.13), `setAttributeModifiers` (>= 1.17),
  `setUnbreakable` (>= 1.11), the light-level `BlockDataMeta`/`Light` path (>= 1.17).
- `DupeFixer` (references `EntityPickupItemEvent`, 1.12+) is only registered on >= 1.12.
- `RegistrableMenuCommand` resolves Paper's `Bukkit#getCommandMap()` /
  `CommandMap#getKnownCommands()` reflectively and degrades gracefully (debug + stacktrace
  log) when unavailable; menu `open_command` handling still works via the
  `PlayerCommandPreprocessEvent` listener in `PlayerListener`.

## PDC item marking & persistent meta (1.14+ guard with legacy fallback)

- `dupe/MenuItemMarker` selects the backing implementation at runtime:
  `PDCMenuItemMarker` on >= 1.16, `NBTMenuItemMarker` (new file, based on ZaminShop's shaded
  item-nbt-api, 1.8.8-compatible) below. The PDC class is never loaded on legacy servers.
- `PDCMenuItemMarker` lowercases the mark before constructing the `NamespacedKey` (upstream
  passed `"DM"`, which `NamespacedKey` rejects; defensive fix, same behavior otherwise).
- `PersistentMetaHandler` is only constructed on >= 1.16 (`VersionHelper.IS_PDC_AVAILABLE`);
  the `[meta]` action already logs "Meta action not supported" when the handler is null, and
  `HasMetaRequirement` returns `invert` when PDC is unavailable (also gated so `DataType`,
  which loads `PersistentDataType` constants, is never class-initialized on 1.8.8).
- `Messages#META_TYPE_UNSUPPORTED` inlines the supported type names instead of calling
  `DataType.getSupportedTypeNames()` so loading the `Messages` enum stays 1.8.8-safe.

## Other deviations

- **Javascript requirement**: upstream shaded `org.openjdk.nashorn` and registered its
  `NashornScriptEngineFactory`. The dependency was not added; `JavascriptRequirement` now
  resolves a `javax.script` engine by name (`JavaScript`/`javascript`/`nashorn`) through the
  shared `ScriptEngineManager`. On Java 8 servers (including Spigot 1.8.8) the built-in
  Nashorn provides the engine; on Java 15+ servers without a JS provider the requirement
  logs once and always evaluates to `false` (graceful degradation, no crash).
- **Update checker**: deleted (see table) — ZaminShop handles update notifications.
- **bStats**: the `Metrics`/chart initialization in `DeluxeMenus#onEnable` was removed;
  ZaminShop already ships its own `ZaminShopMetrics`. bStats remains a compile dependency of
  ZaminShop itself (untouched).
- **PAPI expansion**: deleted (see table) — ZaminShop owns placeholder registration.
- `DeluxeMenus` remains a `JavaPlugin` subclass so the engine can still be driven standalone;
  engine integration (instantiation/registration from ZaminShop's own plugin) is a later
  subtask, as are the commerce actions.
- Upstream resources (`gui_menus/*.yml` examples, `paper-plugin.yml`) were not copied —
  ZaminShop provides its own resources/config layout.

## Build status at time of embedding

- `mvn compile` — BUILD SUCCESS (release 8)
- `mvn test` — 433 tests, 0 failures, 0 errors (unchanged; no existing ZaminShop test was
  modified and no new tests were required)
- `mvn verify -DskipTests` (includes animal-sniffer `java18` signature check) — BUILD SUCCESS

## Build/tooling note

The repository `.gitignore` rule `libs/` also matched the engine source path
`src/main/java/net/zaminmc/zaminshop/libs/` and would have silently excluded the embedded
engine from version control. It was anchored to the repository root (`/libs/`, which does not
exist) so the engine source stays trackable. No other build configuration was touched and no
dependency was added to `pom.xml`.

## Phase D part 2 — managed engine entry + ZaminShop commerce actions

### Engine entry (DeluxeMenus -> DeluxeMenusEngine)

- `DeluxeMenus` (a `JavaPlugin` subclass) was refactored into **`DeluxeMenusEngine`**, a plain
  managed class that is no longer a `Plugin`. It is constructed with
  `new DeluxeMenusEngine(ZaminShopPlugin host, File menusDirectory)` and is owned/lifecycle-managed
  by `ZaminShopPlugin` (`getDeluxeMenusEngine()`).
- Lifecycle: `boolean start()` (engine-equivalent of `onEnable`: load engine config, marker/dupe
  fixer, cooldown sweep task, Vault/item hooks, load menus, register listeners, BungeeCord channel)
  and `stop()` (engine-equivalent of `onDisable`: close open engine menus, unregister engine
  listeners by reference, stop the sweep task, clear caches). `reloadMenus()` reloads config + menus.
- Host-provided environment: `getLogger()`, `getServer()`, `getDataFolder()`, `getHostPlugin()`,
  `getVersion()`, `getResource(path)` (reads from the shaded jar via the classloader); scheduler
  helpers (`runTask`, `runTaskLater`, `runTaskAsynchronously`, `runTaskTimerAsynchronously`) route
  through the host plugin so the engine itself never appears to Bukkit as a plugin owner.
- Engine-owned config: `gui/deluxemenus/config.yml` inside the host data folder (never ZaminShop's
  own `config.yml`). Minimal option set: `debug`, `max_ephemeral_cooldown_seconds`,
  `suppress_default_italics` (the options still used by engine code; update checker / menus-list
  options died with their features). GeneralConfig was reduced accordingly.
- Menus directory: caller-provided; ZaminShop passes `<dataFolder>/shops/menus/`. New
  `DeluxeMenusConfig#loadMenusFromDirectory()` loads every `*.yml` directly in that directory; the
  legacy `gui_menus` section of the engine config is still honoured (`loadGUIMenus`).
- Wiring: `ZaminShopPlugin.load()` starts the engine after settings/language load and the ZMenu
  registry activation (so `shops/menus/example-menu.yml` is copied first). A failed engine start is
  logged severe but does **not** disable ZaminShop; DeluxeMenus menus only resolve while the engine
  is up. `onDisable()` stops the engine first.
- Default content: `shops/menus/example-menu.yml` ships in `src/main/resources` and is copied on
  first start by `ShopFileManager.copyDeluxeMenusMenuDefaults(...)` (same pattern as the bundled
  categories/shared menus).
- PlaceholderAPI is now optional: upstream hard-required it (and disabled without it). The engine
  skips that check; `StringUtils.replacePlaceholders` detects PAPI presence via a lazy holder and
  passes strings through untouched when it is absent.
- Shutdown hardening (deviation from upstream, needed because the engine is not a `Plugin`):
  `Menu.unloadForShutdown` now also unregisters menu commands and stops refresh tasks;
  `EphemeralCooldownManager` gained `stopSweepTask()`; the engine never calls
  `Bukkit.getScheduler().cancelTasks(host)` (it would cancel ZaminShop's own tasks).
- `ActionType.getByStart` now matches the longest identifier. Upstream iterated a HashMap and could
  nondeterministically resolve `[broadcastsound]` to `[broadcast]`; this became load-bearing with the
  new `[zshop_sell]` / `[zshop_sellall]` pair.

### New commerce click actions (`[zshop_*]`)

Registered in `ActionType`, implemented in `ClickActionTask` (same delay/chance chaining and
placeholder parsing as every upstream action) delegating to **`ZShopCommerceActions`**
(`net.zaminmc.zaminshop.libs.deluxemenus.action`), which calls the same `ShopManager` services
ZaminShop's own configured action handler uses:

| Action | Syntax | Behavior |
| --- | --- | --- |
| `ZSHOP_OPEN` | `[zshop_open] <category>` | resolve + `openShopMenu(directAccess=false)`; empty/`main`/`main-menu` opens `openShopMain`; unknown category sends ZaminShop's invalid-shop notice |
| `ZSHOP_BACK` | `[zshop_back]` | reopens the previous ZaminShop runtime session via the host session manager; falls back to `openShopDirectory` |
| `ZSHOP_BUY` | `[zshop_buy] <category> <itemId> [amount]` | `handleItemBuy` / `handleCommandBuy` / `handlePermissionBuy` / `handleEnchantmentBuy` per item type (amount defaults to 1) |
| `ZSHOP_SELL` | `[zshop_sell] <category> <itemId> [amount]` | `handleItemSell(..., sellAll=true)` for ITEM items (amount defaults to 1) |
| `ZSHOP_SELL_ALL` | `[zshop_sellall] [category] [itemId]` | without arguments opens the sell-all GUI (`SellGuiManager.open`); with arguments `handleItemSellAll` |
| `ZSHOP_AMOUNT_SELECTOR` | `[zshop_amount_selector] <buy|sell> <category> <itemId>` | opens ZaminShop's `AmountSelectorMenu` (same constructor path as its own item clicks) |
| `ZSHOP_FAVORITES` | `[zshop_favorites]` | `openFavorites` |
| `ZSHOP_RECENT` | `[zshop_recent]` | `openRecentTransactions` |
| `ZSHOP_SEARCH` | `[zshop_search]` | `requestSearchInput` |

Category resolution always goes through `ShopManager.resolveShop`, items through
`shop.getShopItem(itemId)`; unknown targets notify the player (notification service, plain-text
fallback when the service is absent) and never open a menu or transact. Pricing/limits/permissions
are never reimplemented: transactions run through the ShopManager exactly as ZaminShop's own
`[buy]`/`[sell]` actions do, with the same `transactionFailureFeedback` notification settings. Menu
opens are deferred one tick via the Folia scheduler (mirroring ZaminShop click handling); a
`[zshop_back]` from an engine menu can usually only fall back to the shop directory because
ZaminShop closes (and resets) its own session when the engine menu takes over the inventory.

### Tests

- `ActionTypeTest` — registration/parsing of the nine `[zshop_*]` types, no prefix overlap with the
  legacy types, deterministic longest-prefix resolution (`[zshop_sell]` vs `[zshop_sellall]`).
- `ZShopCommerceActionsTest` — argument parsing (split/main-menu/amount/selector-mode) and
  transaction delegation against a mocked `ShopManager` (Mockito, following existing ZaminShop test
  style; the Folia scheduler static is stubbed so one-tick opens run inside the test).
- `EngineConfigTest` — engine-owned config file location/defaults, GeneralConfig reads, legacy
  `debug: true/false` normalization, invalid-value fallback.
- Suite status: **467 tests, 0 failures, 0 errors** (433 existing + 34 new).

## Phase D part 3 — cutover (DeluxeMenus becomes the only menu engine)

The ZMenu engine (all `gui/menu` Z* classes, `ZMenuRegistry`/`ZMenuLoader`, the configured
renderers/sessions/action handlers and the glue listeners) was deleted. DeluxeMenus now renders every
shop menu; ZaminShop keeps only its non-menu surfaces (sell GUI, currency selection, sign/chat input).

Data flow: event → engine listener (`libs/deluxemenus/listener`) → menu config placeholders
(`%zshop_*%` from `EngineMenuDataService` per-player snapshots + ZaminShop context via
`EngineMenuPlaceholderResolver`) → `[zshop_*]` click action → `ZShopCommerceActions` → `ShopManager`
(same transaction methods as before; pricing, permissions and notifications unchanged).

Key changes:

- `PlayerData` tracks the open menu as a serialized target string (`openMenuId`,
  e.g. `category:food:1`) with `previousMenuTarget` as the back chain
  (`advanceBackTarget`); `MenuNavigationService` records it on transitions and
  reopens it on manual closes (`back-on-close`).
- `ShopManager` prepares the snapshot and opens the engine menus
  (`shop-main`, `category`, `favorites`, `recent`, `search`, `amount-selector`,
  `bulk-buy`, `bulk-sell`, `purchase-confirmation`) under `shops/menus/`;
  pending trades (amount/price/return target) live in `EngineMenuDataService`.
- ZaminShop's click/close/drag listeners skip engine menus entirely (the engine
  has its own listener) and still handle the sell GUI, currency selection and
  gui-owned item sanitation.
- The currency selection GUI stays a ZaminShop-built inventory; the sell GUI
  layout moved to `sell-gui.yml` (native schema) because it is an interactive
  input surface, not a display menu.
- Configs: `menus/*.yml` and `shops/shared_menus/*` were converted into
  DeluxeMenus-syntax files under `shops/menus/`; `shops/main-menu.yml` was
  replaced by `shops/menus/shop-main.yml` (the catalog reads its `open_command`).
  `example-menu.yml` is kept.
- `MenuSettingsValidator` validates the engine menu files (title, items,
  materials, engine action identifiers); `ConfigCompatibilityValidator` checks
  `[zshop_*]`/engine actions.
- Tests ported to the new flow (481 total, 0 failures): session/back-target
  tests now cover `openMenuId` + `EngineMenuDataService` snapshots, the bundled
  resource test validates the engine configs, and the click-handler tests cover
  the engine-menu routing.

Open follow-ups: category-file special elements (e.g. balance) render as
display-only snapshot items at their configured slot; per-category pagination
layout is honored, but engine menu navigation buttons live in the shipped
configs rather than per-category files.

## Phase E stage 2 — reflection subsystem adoption

Stage 1 added the structural reflection subsystem (`net.zaminmc.zaminshop.platform.reflect`,
31 files + design doc, 92 tests). Stage 2 applies it across the codebase. Everything in this
section is uncommitted on `wip/single-shop-conversion` (same policy as the engine embed).

### HookReflection migrated onto ScopedReflectionCache (classloader-leak fix)

`util/HookReflection` kept its full public surface (20+ callers across the economy, item and
language provider layers) as a thin facade over `ReflectionCache.shared()`:

- The static `CLASS_CACHE`/`METHOD_CACHE` maps (which pinned every optional provider's class
  loader forever after a disable/reload) are gone. Class lookups run through
  `ReflectionCache.scoped(loader).locateClass(...)`: the plugin-own loader first (shaded and
  server classes), then the loaders of every enabled plugin (the Paper isolation fallback,
  unchanged). Positive results land in the owning loader's weak segment; a class found under
  a provider loader dies with that loader. Absence is deliberately never cached, so a
  provider that enables later is still discovered (the old semantics).
- Method accessors (`MethodHandle` preferred, reflective fallback) are cached per `Method`
  through the shared cache, which routes foreign members into the provider's weak segment.
  The cheap `getMethod`/compatible-scan resolution itself is uncached, as before.
- Behavior contract preserved for every caller: `null`/`false` on missing classes or members,
  invocation failures, access refusals and linkage errors; `unwrapOptional` unchanged; the
  assignable-parameter fallback for interface-typed methods is byte-identical.
- Lifecycle wiring (provider disable/reload): `HookReflection.invalidatePlugin(name)` is
  called from `ZaminShopPlugin.refreshHooksForLatePlugin` (late enable / provider reload,
  via the existing `HookLateLoadListener` debounce); `HookReflection.invalidateProviders()`
  clears the whole cache on every ZaminShop reload (`beginLifecycleReload`) and on shutdown
  (`onDisable`).

### Capability classes consolidated onto runtime probing

- `ServerCapabilityDetector` now probes every capability independently through
  `PresenceProbe` (class negatives cached by name in the shared reflection cache):
  flattening = `RED_WOOL` registered; legacy durability = generic `WOOL` registered; custom
  model data = `ItemMeta#hasCustomModelData`; hex colors = bungee `ChatColor#of`; modern
  sounds = `Sound#UI_BUTTON_CLICK` constant (1.9 long names, probed on the enum itself);
  offhand = `PlayerInventory#getItemInOffHand`; adventure = `net.kyori.adventure.text.Component`
  loadable; long inventory titles = `COMPOSTER` registered (the 1.14 registry marker — the
  32-char window-title cap is a protocol behavior with no API of its own). The two inference
  bugs (`modernSounds = flattening`, `longInventoryTitles = offhand`) are gone.
- `VersionCapabilityMatrix` is probe-first with a per-instance memo (capabilities bind to one
  runtime snapshot). `PresenceProbe` was made overridable so tests can simulate runtimes.
  Documented version rules kept ONLY where behavior genuinely differs despite identical
  signatures or the probe is not expressible against the 1.20.4 compile classpath: legacy
  spawn-egg `EntityTag` (1.11 rename `SPAWNER` while the registry is still legacy), legacy
  banner base color (pre-1.13 registry), item components (1.21+). Everything else is a
  structural probe (`getCustomEffects`, `setBasePotionType`, `OminousBottleMeta` class +
  `OMINOUS_BOTTLE`, `PlayerProfile` + `Bukkit#createPlayerProfile`, `BannerMeta#addPattern`,
  `SHIELD` + `BlockStateMeta`, `GOAT_HORN` + `MusicInstrument`, `ArmorTrim`,
  `ItemMeta#setAttributeModifiers`, `ItemMeta#setUnbreakable`).
- `MaterialNameResolver`'s numeric-id lookup now goes through `PresenceProbe` +
  `ReflectionCache` accessors instead of raw `getMethod`. `LegacyItemStackHandler` was
  reviewed: it already routes through probed capabilities (`RuntimeMaterialMatcher` matches
  both registry generations) and needed no change.
- No per-version mapping table was introduced. `ServerCapabilities` kept its public shape
  (existing constructors/tests unchanged).

### Re-added DeluxeMenus item hooks (no compile-time dependencies)

The six hooks deleted during the embed (missing compile deps) are re-added under
`libs/deluxemenus/hooks/` as reflection-based implementations of the upstream `ItemHook`
SPI, resolving each provider's API classes through **the provider's registered plugin class
loader** (`Bukkit.getPluginManager().getPlugin(name).getClass().getClassLoader()`) and the
scoped reflection cache:

| Hook id (upstream) | Prefix | Provider | Entry points used (structural contract) |
| --- | --- | --- | --- |
| `itemsadder` | `itemsadder-` | ItemsAdder | `dev.lone.itemsadder.api.CustomStack#getInstance(String)`, `#getItemStack()`, `#byItemStack(ItemStack)`, `#getId()` |
| `mmoitems` | `mmoitems-` | MMOItems | `net.Indyuce.mmoitems.MMOItems` static field `plugin`, `#getTypes()` + registry `get(String)` (fallback `get(Object)`), `#getItem(Type, String)`, static `#getTypeName(ItemStack)`/`#getID(ItemStack)` |
| `mythicmobs` (new — no upstream hook existed) | `mythicmobs-` | MythicMobs | `io.lumine.mythic.bukkit.MythicBukkit#inst()`, `#getItemManager()` + `ItemManager#getItemStack(String)`, `#isMythicItem(ItemStack)`, `#getMythicTypeFromItem(ItemStack)` |
| `craftengine` | `craftengine-` | CraftEngine | `net.momirealms.craftengine.bukkit.api.CraftEngineItems#byId(String)` → `BukkitItemDefinition#buildBukkitItem()` (upstream ladder) and `net.momirealms.craftengine.core.util.Key#of(String,String)` + `#byId(Key)` → `#buildItemStack()` (typed-key ladder); reverse via `#getCustomItemId(ItemStack)` / `#byItemStack` + `id().asString()` |
| `ecoitems` | `ecoitems-` | EcoItems | Kotlin objects `EcoItems.INSTANCE` / `EcoItemFinder.INSTANCE` via static fields, `EcoItems#getByID(String)`, `EcoItem#getItemStack()`/`#getID()`, `EcoItemFinder#find(ItemStack)` |
| `executableitems` | `executableitems-` | ExecutableItems | `com.ssomar.score.api.executableitems.ExecutableItemsAPI#getExecutableItemsManager()`, manager `getExecutableItem(String)`/`(ItemStack)` (Optionals flattened), `ExecutableItemInterface#buildItem(1, Optional.empty())`, `#getId()` |

Implementation notes:

- `ReflectiveItemHook` (new base) implements the upstream hook semantics exactly:
  `getItem` returns the resolved `ItemStack` or the stone fallback, per-id caching with
  `SimpleCache#clearCache`, `itemMatchesIdentifiers` compares provider ids
  case-insensitively. Every binding resolution is cached in the provider loader's scoped
  segment; the binding self-heals on provider reload (compares class loaders, closes the old
  segment) and is released promptly when the provider is disabled or the engine stops
  (`DeluxeMenusEngine#refreshItemHooks` / `stop` → `release()`), so no provider loader is
  pinned after disable.
- Registration mirrors upstream `setUpItemHooks` (register when the provider plugin is
  enabled) via `ReflectiveItemHooks.registerAll`; late-loading providers get a fresh
  registration pass from the host's `refreshHooksForLatePlugin`.
- **Live-test limitation (honest):** ItemsAdder, MMOItems, MythicMobs, CraftEngine, EcoItems
  and ExecutableItems do not run in this sandbox, so these hooks could not be tested against
  the real plugins. They are covered by child-first fake provider class loaders in
  `ReflectiveItemHookTest` (fixtures under `src/test/java/dev/lone/...`,
  `net/Indyuce/...`, `io/lumine/...`, `com/willfp/...`, `net/momirealms/...`,
  `com/ssomar/...`, plus a foreign `Plugin` fixture): five hooks are verified end-to-end
  (entry-class resolution through the provider loader, stone fallback, id matching, caching,
  reload-across-loaders, disable, release); the MMOItems harness verifies the binding path
  and the graceful contract (registry lookups that do not resolve degrade to stone without
  throwing). The entry-point signatures above were taken from the upstream DeluxeMenus
  sources and from ZaminShop's own provider layer; they need one smoke test on a real server
  before release.

### Folia scheduling audit (result: no code changes required)

All ZaminShop task scheduling goes through `ZaminShopPlugin.scheduler()` (FoliaLib's
`WrappedScheduler`: `runNextTick`/`runTimer`/`runAsync` transparently map to the global,
region and entity schedulers on Folia and to the Bukkit scheduler elsewhere). Audited
surfaces: webhook drain timer, shops-load task, vault refresh, transaction lock callbacks and
command dispatch (deferred with `runNextTick`), database completion callbacks
(`FavoriteService`/`RecentTransactionService` hop back to the main scheduler with
`whenComplete(..., runNextTick(...))`), player load/fail paths (`PlayerManager`), paste
service, late-load hook refresh (debounced `runNextTick`), engine menu opens (`[zshop_*]`
actions defer one tick through the Folia scheduler), and `SignInputBackend` (explicit Folia
branch). The only direct `Server#getScheduler` use is inside the embedded engine's
host-routed helpers (`runTask`/`runTaskLater`/`runTaskAsynchronously`/`runTaskTimerAsynchronously`),
which schedule global-scope work (commands, messages) owned by the host plugin — correct on
Folia's global scheduler. No Bukkit state is touched off-scheduler; no violations found.

### Startup diagnostics

`ZaminShopStartupReporter.logStartupSummary` (startup phase) now reports, on top of the
existing server/Java/economy lines: the scheduler mode (Folia/Paper/Spigot/legacy fallback)
inline with the platform line, a one-line probe-backed capability summary
(`Capabilities: flattening on | modern sounds on | long titles on | hex colors on |
offhand on | adventure on`) and the resolved engine item hooks (`Item hooks: itemsadder,
nexo, ...` or `none`). Reflection detail stays at debug level (one detail line; probe
negatives are cached in the shared reflection cache, so no repeated failure spam).

### Tests

Suite: **508 tests, 0 failures, 0 errors** (`mvn clean test`, true count). Delta vs the
stage-1 baseline of 485: +23 (VersionCapabilityMatrixTest rewritten to probe simulation +
memoization checks, new `ServerCapabilityDetectorTest` pinning capability independence,
HookReflectionTest extended (facade contracts, invalidation cycle, static/instance,
graceful failures), new `ReflectiveItemHookTest` (fake-classloader hook SPI resolution,
provider reload/disable lifecycle, registrar)). `mvn verify` (includes the animal-sniffer
java18 signature check) is part of the stage gate.

## Phase G defect fix — legacy-safe `VersionHelper` static init

Live boot on Paper 1.8.8 (build 445) crashed in `VersionHelper.<clinit>` with
`java.lang.NoSuchFieldError: BARREL`: the static `CHEST_INVENTORY_TYPES` list was built
eagerly in the static initializer with direct enum constant references, and
`InventoryType.BARREL`/`LECTERN` (1.14) plus `SHULKER_BOX` (1.11) do not exist on
1.8.8-era servers. Because the initializer runs before any version gate in the class,
the whole engine failed to start (the Phase D "never classload Paper-era classes on
legacy servers" guarantee was violated by *constant* references, not by class loading).

Deviation from upstream `utils/VersionHelper.java`:

- The chest-like container types (`BARREL`, `CHEST`, `CRAFTING`, `CREATIVE`,
  `ENDER_CHEST`, `LECTERN`, `MERCHANT`, `SHULKER_BOX`) are now carried as a
  `String[]` name list and resolved lazily, once per server, through
  `InventoryType.valueOf(name)` inside `chestInventoryTypes()`; unknown names are
  skipped (`IllegalArgumentException` catch). The class initializer therefore performs
  no `InventoryType` field access and cannot see a `NoSuchFieldError` on legacy
  servers.
- `getValidInventoryTypes()` keeps the exact upstream filtering semantics
  (`CHEST` and chest-like container types excluded from the valid menu types);
  on modern servers the resolved list is identical to the old constant list, on
  1.8.8 it is the subset the server actually knows.
- Everything else in the class (version parsing, feature flags) is unchanged.

Regression test: `VersionHelperLegacyStaticInitTest` inspects the compiled class with
ASM (no Bukkit classes are loaded, JVM 8-level): `<clinit>` must contain zero
`InventoryType` field accesses, `chestInventoryTypes()` must resolve via
`InventoryType.valueOf(String)`, and all eight type names must ship as string
constants. All three assertions fail against the pre-fix bytecode.

### Phase G follow-up — monotonic version encoding (root cause of the legacy gate failures)

Fixing the `CHEST_INVENTORY_TYPES` `<clinit>` crash exposed a second, deeper defect in the
same class: the version scheme itself was not monotonic across the 1.8/1.9 boundary.
`getCurrentVersion()` encoded "1.8.8" as `188` and compared it against constants declared
as Java literals (`1_16` = `116`, `1_13` = `113`, `1_12` = `112`, `1_11` = `111`,
`1_9` = `9`, `1_17` = `117`), so on 1.8.8 every gate up to 1.19 evaluated TRUE and the
engine classloaded modern Bukkit classes that do not exist on legacy servers. Confirmed
live on Paper 1.8.8 after the `<clinit>` fix: `MenuItemMarker` selected
`PDCMenuItemMarker` (`NoClassDefFoundError: org/bukkit/NamespacedKey`) because
`IS_PDC_AVAILABLE` was wrongly true.

Deviation:

- `utils/ServerVersionNumber.java` (new file) encodes the server version as
  `major * 10000 + minor * 100 + patch` (1.8.8 → 10808, 1.9 → 10900, 1.16.5 → 11605,
  1.21.10 → 12110, 26.4 → 260400) — monotonic over the whole supported range, so every
  `VersionHelper` gate now evaluates correctly on legacy and modern servers. The class
  is deliberately Bukkit-free so the mapping can be unit tested on its own.
- `VersionHelper` constants were re-declared in the new encoding (`V1_9 = 10900`,
  `V1_16 = 11600`, ...) and `getCurrentVersion()` delegates to
  `ServerVersionNumber.parse(...)` (the Guava `Ints.tryParse` string-concat scheme is
  gone). Gate outcomes on 1.9+ are unchanged; 1.8.x and 1.10/1.11 boundaries are now
  correct.

### Phase G follow-up — verification-time classload isolation in `MenuItem`

With correct gates, Paper 1.8.8 still crashed with
`NoClassDefFoundError: org/bukkit/block/data/BlockData` while linking `MenuItem`.
Root cause: `MenuItem.getItemStack` held local variables typed with 1.13+/1.17+/1.21.4+
API types (`BlockDataMeta`, `BlockData`, `Light`, `CustomModelDataComponent`,
`TrimMaterial`, `TrimPattern`, `ArmorTrim`, `ArmorMeta`). The JVM bytecode verifier
resolves stack-map frame types while LINKING a class — runtime version gates cannot
prevent that — so `new MenuItem(...)` on 1.8.8 failed even though every gated block
would have been skipped. Deviation: the three gated blocks (light level, Custom Model
Data component, armor trim) moved into new classes that are only linked when their
version gate passes:

- `menu/MenuItemLightSupport.java` (1.17+, behind `hasAttributeModifiers()`)
- `menu/MenuItemComponentSupport.java` (1.21.4+, behind `IS_CUSTOM_MODEL_DATA_COMPONENT`)
- `menu/MenuItemArmorTrimSupport.java` (1.19.4+, behind `hasArmorTrim()`)

Behavior on modern servers is unchanged (same logic, same debug messages); on legacy
servers the helper classes are simply never loaded. The `Damageable` damage path and the
`ModernItemMetaReflect` bridges needed no change (their modern types never appear in
stack-map frame types, so resolution stays lazy at execution time).

Regression tests: `ServerVersionNumberTest` (version parsing, monotonicity across
1.8 → 26.x, the pinned 1.8.8 < 1.9 < 1.16 ordering) and `VersionHelperLegacyStaticInitTest`
(bytecode: `<clinit>` performs no `InventoryType` field access, chest types resolve via
`InventoryType.valueOf`, names ship as strings). All fail against the pre-fix bytecode.

### Phase G — Folia regionized threading support (engine made Folia-safe)

Before this change every Folia version logged two designed-degradation ERROR lines and
the embedded engine did not start at all. Exact refusal cause, from the recorded Folia
console logs (e.g. Folia 26.3 build 31):

```
ERROR]: [ZaminShop] DeluxeMenus engine failed to start; ZaminShop continues on its own menu engine.
java.lang.UnsupportedOperationException
	at org.bukkit.craftbukkit.scheduler.CraftScheduler.handle(CraftScheduler.java:517)
	at org.bukkit.craftbukkit.scheduler.CraftScheduler.runTaskTimerAsynchronously(CraftScheduler.java:251)
	at ...libs.deluxemenus.DeluxeMenusEngine.runTaskTimerAsynchronously(DeluxeMenusEngine.java:435)
	at ...libs.deluxemenus.cooldown.EphemeralCooldownManager.startSweepTask(EphemeralCooldownManager.java:130)
	at ...libs.deluxemenus.DeluxeMenusEngine.start(DeluxeMenusEngine.java:154)
```

Upstream DeluxeMenus schedules everything through the global `BukkitScheduler`. Folia
removed the async timer variants of that API (`runTaskTimerAsynchronously` throws
`UnsupportedOperationException`), so `EphemeralCooldownManager.startSweepTask()` aborted
`DeluxeMenusEngine.start()` before menus were ever loaded. Because the legacy ZMenu
engine was deleted in Phase D, the embedded engine IS the only menu surface: on Folia
no shop menu opened at all (main menu, category pages, list/search, amount selector and
purchase confirmation are all engine menus). Only the native surfaces kept working: the
sell GUI (`SellGuiManager`), currency selection and the transaction services. The first
ERROR line's wording ("continues on its own menu engine") was stale Phase-C text and was
corrected; the host's second ERROR line ("shop menus will not open until it is fixed")
was already accurate.

Decision: the engine was made Folia-safe (the preferred architecture), not degraded
further. All scheduling goes through a new engine-owned facade,
`libs/deluxemenus/schedule/EngineSchedulers`, which wraps the host plugin's shared
FoliaLib instance (bundled and shaded since Phase E, already used by ZaminShop itself on
every platform). On Paper FoliaLib delegates to exactly the Bukkit scheduler calls
upstream used, so Paper behavior is unchanged; no Folia-specific Bukkit classes are
referenced anywhere, so nothing Folia-specific is ever loaded on Paper. Routing rules:

- Context-free work (cooldown sweep, placeholder resolution, item building) stays on the
  async pool — `runTimerAsync` on both platforms, identical to upstream's
  `runTaskTimerAsynchronously` on Paper.
- Viewer-context work (inventory creation/fill, `openInventory`, `closeInventory`, item
  writes, placeholder updates that mutate item meta, click actions) is routed to the
  acting player's entity scheduler, because under regionized threading the player's
  inventory belongs to their region thread. On Paper the entity scheduler IS the main
  thread, which is the same thread upstream's `runTask`/`runTaskLater` used.
- `Menu`'s static registries (`menus`, `menuHolders`, `lastOpenedMenus`) became
  concurrent collections: with per-viewer region threads, different players' menu
  lifecycles genuinely race.
- `Menu.openMenu` gained an owner check (`isOwnedByCurrentRegion`) and hops to the
  viewer's thread when called from a foreign thread (console dispatch, transaction
  callbacks); the refresh phase was restructured into evaluate-async + write-on-viewer-
  thread, with an inventory-size snapshot (`inventorySize`) so the async phase never
  reads Bukkit state, and a stale-refresh guard that drops the write when the menu was
  closed meanwhile.
- Repeating engine tasks are cancelled by handle (`EngineSchedulers.Cancelable`, backed
  by FoliaLib `WrappedTask` or `BukkitTask`) since the engine is not a `Plugin` and
  Bukkit cannot cancel its tasks by owner. `ClickActionTask` became a plain `Runnable`.

Files touched: `schedule/EngineSchedulers.java` (new), `DeluxeMenusEngine.java`,
`cooldown/EphemeralCooldownManager.java`, `menu/MenuHolder.java`, `menu/Menu.java`,
`menu` click dispatch in `config/DeluxeMenusConfig.java`, `action/ClickActionTask.java`,
`listener/PlayerListener.java` (close cleanup), `dupe/DupeFixer.java` (login sweep).

Verification: `EngineSchedulersTest` (7 tests) pins the routing decisions without a
server (Paper → async-pool timer, Folia → viewer entity timer, owned/foreign-thread hop
behavior, handle cancellation). Suite: 599 tests green (592 + 7), `mvn verify` clean.
The full Folia matrix was re-run with the fixed jar: 13/13 published versions boot=PASS,
plugin=PASS, 0 error lines (previously each version logged the 2 degradation ERRORs),
and every version logs the new notice ("Folia regionized threading detected; the
embedded DeluxeMenus engine routes menu and timer scheduling through the entity/global
region schedulers.") followed by "10 GUI menus loaded!". A scripted console session on
Folia 26.3 (Java 25) additionally dispatched `zaminshop reload` from the console
("Reload complete in 229ms", "Loaded 8 shops and 272 items", no exceptions) and shut the
server down cleanly. Honest limit: menu clicks (open category → select item → amount
selector → confirm) cannot be scripted headlessly because there are no players on a
headless server; the click path is covered by the unit-level routing tests plus the
fact that click actions, which previously ran through the same global scheduler, are
now entity-dispatched by the same facade that was live-verified at boot and reload.
