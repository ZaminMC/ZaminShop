# Changelog

## 0.7.0

Single shop, quick trades, and hardened integrations.

### Changed

- ZaminShop is now a single shop plugin: one shop menu (`shops/main-menu.yml`), one `/shop` command, and categories as plain files in `shops/categories/`. The old `shops_registration.yml` and pack folders keep loading for upgraded servers but are no longer shipped.
- Shift-left on a shop item instantly buys one; shift-right instantly sells the whole inventory of that item. Both are remappable in `gui-settings.yml` under `click-actions`, where favorites moved to middle-click.
- Added a "Max" control to the classic amount selector that fills the selector to the effective maximum for the trade.
- `/sell hand` now falls back to the offhand on 1.9+ when the main hand is empty.
- Added `/zaminshop setprice <buy> [sell]`: hold a shop item, run the command, and the category file is updated and reloaded. Requires `zaminshop.admin.setprice`.
- Added a `confirm-sells` player preference that routes amount-selector sales through the purchase confirmation menu. Off by default.
- Messages and menu text accept MiniMessage-style tags (`<red>`, `<bold>`, `</red>`, ...) alongside legacy `&` codes. Gradients are not translated and pass through untouched.

### Fixed

- Fixed money leaks in integer currencies (PlayerPoints, MySQL-Tokens, VotingPlugin, TokenManager): fractional prices truncated silently, undercharging buys and paying zero tokens for fractional sales. Charges now round up and payouts round down.
- Fixed MySQL-Tokens wiping a player's entire token balance when the balance shifted during a sale.
- Fixed a withdraw that moved nothing being reported as success, which could hand out items for free if a provider call silently failed.
- Fixed the plugin being disabled from the database thread when a mid-runtime MySQL or SQLite reconnect failed; the connection now retries and logs instead.
- Fixed search on non-English servers: item names in Cyrillic, Greek, CJK, and Arabic scripts are now searchable, and diacritics fold (`cafe` finds `café`).
- Fixed search matching a category name pushing every item in it above real item matches; shop-name matches now rank below item matches.
- Fixed lang-backed menu placeholders (`%zaminshop-sell-summary-name%` and friends) never resolving because the lookup mixed separator styles.
- Fixed the `owned` placeholder always reporting an empty value; it now reports true/false from the permission check.
- Fixed `/zaminshop hooks` being blocked behind debug mode on console.
- Fixed PlayerPickupItemEvent usage on 1.12+; the modern pickup event is registered on servers that support it.
- Fixed stale `storage-buyable` values: `%storage-buyable%` and `%zaminshop_storage_buyable%` now compute live from the selected item and return 0 outside the amount selector.

### Added

- `/zaminshop migratefrom shopguiplus` and `/zaminshop migratefrom economyshopgui`: one-command conversion of both competitors' shop configs into ZaminShop categories, with a main-menu merge and a full report of what moved and what was skipped. Verified against the bundled configs of ShopGUIPlus 1.113.0 and EconomyShopGUI 7.3.2.
- `/zaminshop placeholders` lists every documented placeholder with the calling player's live values.
- Integrations that enable after ZaminShop now hook in automatically (economy providers, item providers, PlaceholderAPI, floodgate, spawner bridges) instead of waiting for a manual reload.
- Amount controls are plain menu items driven by click actions: `[amount] set/add/remove <n>`, `[amount] max`, `[amount-input]`. The old `type: AMOUNT_CONTROL` and `amount-action` metadata report a validation message with the replacement.
- PlaceholderAPI keys are snake_case only and internal menu placeholders are kebab-case only; removed aliases report the exact spelling that works.
- New permissions: `zaminshop.admin.migrate`, `zaminshop.admin.setprice`, `zaminshop.player.placeholders`.
